package com.prototype.importservice.service;

import com.prototype.importservice.domain.*;
import com.prototype.importservice.format.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class ImportService {

    private static final Logger log = LoggerFactory.getLogger(ImportService.class);

    private final InputFileRepository inputFileRepository;
    private final ImportedPaymentRepository paymentRepository;
    private final ApplicationLogRepository logRepository;
    private final FileDiscoveryService fileDiscoveryService;
    private final BankplCsvParser bankplParser;
    private final PaypalCsvParser paypalParser;
    private final CustcanCsvParser custcanParser;
    private final PaymentConverter converter;

    public ImportService(InputFileRepository inputFileRepository,
                         ImportedPaymentRepository paymentRepository,
                         ApplicationLogRepository logRepository,
                         FileDiscoveryService fileDiscoveryService,
                         BankplCsvParser bankplParser,
                         PaypalCsvParser paypalParser,
                         CustcanCsvParser custcanParser,
                         PaymentConverter converter) {
        this.inputFileRepository = inputFileRepository;
        this.paymentRepository = paymentRepository;
        this.logRepository = logRepository;
        this.fileDiscoveryService = fileDiscoveryService;
        this.bankplParser = bankplParser;
        this.paypalParser = paypalParser;
        this.custcanParser = custcanParser;
        this.converter = converter;
    }

    @Transactional
    public InputFile triggerImport(UUID fileId, String traceId) {
        InputFile inputFile = inputFileRepository.findById(fileId)
                .orElseThrow(() -> new ResourceNotFoundException("Input file not found: " + fileId));

        // Duplicate import check (FR-006A)
        if (List.of("COMPLETED", "COMPLETED_PARTIAL", "COMPLETED_EMPTY").contains(inputFile.getImportStatus())) {
            throw new DuplicateImportException("File already imported: " + inputFile.getFileName(), fileId);
        }

        InputProfileType profile = fileDiscoveryService.detectProfile(inputFile.getDirectoryPath());
        if (profile == InputProfileType.PROFILE_UNKNOWN) {
            inputFile.setImportStatus("FAILED");
            inputFile.setErrorMessage("File path does not match any configured CSV input profile");
            inputFileRepository.save(inputFile);
            writeLog("FILE_IMPORTED", "import-service", "InputFile", fileId, "FAILURE",
                    "Profile unknown for directory: " + inputFile.getDirectoryPath(), traceId);
            throw new ProfileUnknownException("File path does not match any configured CSV input profile", fileId);
        }

        inputFile.setImportStatus("IN_PROGRESS");
        inputFileRepository.save(inputFile);

        try {
            String fullPath = inputFile.getDirectoryPath() + "/" + inputFile.getFileName();
            List<ParsedRow> rows = parseFile(profile, fullPath);

            if (rows.isEmpty()) {
                inputFile.setImportStatus("COMPLETED_EMPTY");
                inputFile.setRecordCount(0);
                inputFile.setValidCount(0);
                inputFile.setInvalidCount(0);
                inputFile.setImportedAt(OffsetDateTime.now());
                inputFileRepository.save(inputFile);
                writeLog("FILE_IMPORTED", "import-service", "InputFile", fileId, "PARTIAL",
                        "File is empty or contains only headers", traceId);
                return inputFile;
            }

            int valid = 0, invalid = 0;
            for (ParsedRow row : rows) {
                ImportedPayment payment = row.valid()
                        ? converter.convert(row, profile, inputFile)
                        : buildInvalidPayment(row, profile, inputFile);
                validatePayment(payment, profile);
                paymentRepository.save(payment);
                if ("VALID".equals(payment.getValidationStatus())) valid++;
                else invalid++;
            }

            String finalStatus = invalid == 0 ? "COMPLETED" : (valid == 0 ? "FAILED" : "COMPLETED_PARTIAL");
            inputFile.setImportStatus(finalStatus);
            inputFile.setRecordCount(rows.size());
            inputFile.setValidCount(valid);
            inputFile.setInvalidCount(invalid);
            inputFile.setImportedAt(OffsetDateTime.now());
            inputFileRepository.save(inputFile);

            writeLog("FILE_IMPORTED", "import-service", "InputFile", fileId,
                    "FAILED".equals(finalStatus) ? "FAILURE" : "COMPLETED_PARTIAL".equals(finalStatus) ? "PARTIAL" : "SUCCESS",
                    "Import completed: valid=" + valid + " invalid=" + invalid, traceId);

            return inputFile;
        } catch (DuplicateImportException | ProfileUnknownException e) {
            throw e;
        } catch (Exception e) {
            log.error("Import failed for file {}: {}", fileId, e.getMessage(), e);
            inputFile.setImportStatus("FAILED");
            inputFile.setErrorMessage(e.getMessage());
            inputFileRepository.save(inputFile);
            writeLog("FILE_IMPORTED", "import-service", "InputFile", fileId, "FAILURE",
                    "Import error: " + e.getMessage(), traceId);
            throw new ImportProcessingException("Import failed: " + e.getMessage(), e);
        }
    }

    private List<ParsedRow> parseFile(InputProfileType profile, String fullPath) throws Exception {
        return switch (profile) {
            case BANKPL -> bankplParser.parse(fullPath);
            case PAYPAL -> paypalParser.parse(fullPath);
            case CUSTCAN -> custcanParser.parse(fullPath);
            default -> throw new ProfileUnknownException("Cannot parse unknown profile", null);
        };
    }

    private ImportedPayment buildInvalidPayment(ParsedRow row, InputProfileType profile, InputFile inputFile) {
        ImportedPayment p = new ImportedPayment();
        p.setInputFile(inputFile);
        p.setSourceProfile(profile.name());
        p.setValidationStatus("INVALID");
        p.setValidationMessage(row.errorMessage());
        return p;
    }

    private void validatePayment(ImportedPayment payment, InputProfileType profile) {
        if ("INVALID".equals(payment.getValidationStatus())) return;

        if (payment.getAmount() == null || payment.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            payment.setValidationStatus("INVALID");
            payment.setValidationMessage("Amount must be a positive number");
            return;
        }
        if (payment.getPaymentDate() == null) {
            payment.setValidationStatus("INVALID");
            payment.setValidationMessage("Payment date is required");
            return;
        }

        boolean hasIdentifier = switch (profile) {
            case BANKPL -> payment.getPayerAccountId() != null && !payment.getPayerAccountId().isBlank();
            case PAYPAL -> payment.getPayerIban() != null && !payment.getPayerIban().isBlank();
            case CUSTCAN -> payment.getPayerTaxId() != null && !payment.getPayerTaxId().isBlank();
            default -> false;
        };

        if (!hasIdentifier) {
            payment.setValidationStatus("INVALID");
            payment.setValidationMessage("Missing payer identifier for profile " + profile.name());
            return;
        }

        payment.setValidationStatus("VALID");
    }

    private void writeLog(String eventType, String serviceName, String entityType,
                          UUID entityId, String outcome, String message, String traceId) {
        try {
            ApplicationLog entry = new ApplicationLog();
            entry.setEventType(eventType);
            entry.setServiceName(serviceName);
            entry.setEntityType(entityType);
            entry.setEntityId(entityId);
            entry.setOutcome(outcome);
            entry.setDetails(java.util.Map.of("message", message));
            entry.setTraceId(traceId);
            logRepository.save(entry);
        } catch (Exception e) {
            log.warn("Failed to write application log: {}", e.getMessage());
        }
    }

    // Exception types
    public static class ResourceNotFoundException extends RuntimeException {
        public ResourceNotFoundException(String msg) { super(msg); }
    }
    public static class DuplicateImportException extends RuntimeException {
        private final UUID fileId;
        public DuplicateImportException(String msg, UUID fileId) { super(msg); this.fileId = fileId; }
        public UUID getFileId() { return fileId; }
    }
    public static class ProfileUnknownException extends RuntimeException {
        private final UUID fileId;
        public ProfileUnknownException(String msg, UUID fileId) { super(msg); this.fileId = fileId; }
        public UUID getFileId() { return fileId; }
    }
    public static class ImportProcessingException extends RuntimeException {
        public ImportProcessingException(String msg, Throwable cause) { super(msg, cause); }
    }
}

package com.prototype.importservice.api;

import com.prototype.importservice.domain.*;
import com.prototype.importservice.service.FileDiscoveryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/files")
public class FilesController {

    private final InputFileRepository inputFileRepository;
    private final ImportedPaymentRepository paymentRepository;
    private final FileDiscoveryService fileDiscoveryService;

    public FilesController(InputFileRepository inputFileRepository,
                           ImportedPaymentRepository paymentRepository,
                           FileDiscoveryService fileDiscoveryService) {
        this.inputFileRepository = inputFileRepository;
        this.paymentRepository = paymentRepository;
        this.fileDiscoveryService = fileDiscoveryService;
    }

    @GetMapping
    public ResponseEntity<List<InputFileSummaryDto>> listFiles() {
        fileDiscoveryService.discoverAndRegisterFiles();
        List<InputFileSummaryDto> result = inputFileRepository.findAll().stream()
                .map(InputFileSummaryDto::from)
                .toList();
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{fileId}")
    public ResponseEntity<InputFileDetailsDto> getFileDetails(@PathVariable UUID fileId) {
        return inputFileRepository.findById(fileId)
                .map(f -> {
                    List<ImportedPayment> payments = paymentRepository.findByInputFileIdOrderByCreatedAt(f.getId());
                    return ResponseEntity.ok(InputFileDetailsDto.from(f, payments));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    // --- DTOs ---

    public record InputFileSummaryDto(
            String id, String fileName, String directoryPath, String formatType,
            String importStatus, Integer recordCount, Integer validCount, Integer invalidCount,
            String importedAt, String createdAt) {
        static InputFileSummaryDto from(InputFile f) {
            return new InputFileSummaryDto(
                    f.getId().toString(), f.getFileName(), f.getDirectoryPath(), f.getFormatType(),
                    f.getImportStatus(), f.getRecordCount(), f.getValidCount(), f.getInvalidCount(),
                    f.getImportedAt() != null ? f.getImportedAt().toString() : null,
                    f.getCreatedAt().toString());
        }
    }

    public record InputFileDetailsDto(
            String id, String fileName, String directoryPath, String formatType,
            String importStatus, Integer recordCount, Integer validCount, Integer invalidCount,
            String importedAt, String errorMessage, List<PaymentDto> payments) {
        static InputFileDetailsDto from(InputFile f, List<ImportedPayment> payments) {
            return new InputFileDetailsDto(
                    f.getId().toString(), f.getFileName(), f.getDirectoryPath(), f.getFormatType(),
                    f.getImportStatus(), f.getRecordCount(), f.getValidCount(), f.getInvalidCount(),
                    f.getImportedAt() != null ? f.getImportedAt().toString() : null,
                    f.getErrorMessage(),
                    payments.stream().map(PaymentDto::from).toList());
        }
    }

    public record PaymentDto(
            String id, String inputFileId, String sourceProfile, String sourcePaymentId,
            String payerAccountId, String payerIban, String payerTaxId, String payerName,
            String amount, String currency, String paymentDate,
            String validationStatus, String validationMessage, String lifecycleStatus) {
        static PaymentDto from(ImportedPayment p) {
            return new PaymentDto(
                    p.getId().toString(),
                    p.getInputFile().getId().toString(),
                    p.getSourceProfile(),
                    p.getSourcePaymentId(),
                    p.getPayerAccountId(),
                    p.getPayerIban(),
                    p.getPayerTaxId(),
                    p.getPayerName(),
                    p.getAmount() != null ? p.getAmount().toPlainString() : null,
                    p.getCurrency(),
                    p.getPaymentDate() != null ? p.getPaymentDate().toString() : null,
                    p.getValidationStatus(),
                    p.getValidationMessage(),
                    p.getLifecycleStatus());
        }
    }
}

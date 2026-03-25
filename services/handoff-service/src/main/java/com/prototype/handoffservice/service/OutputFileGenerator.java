package com.prototype.handoffservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.prototype.handoffservice.config.OutputPathConfig;
import com.prototype.handoffservice.domain.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Component
public class OutputFileGenerator {

    private static final Logger log = LoggerFactory.getLogger(OutputFileGenerator.class);
    private static final DateTimeFormatter FILENAME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss").withZone(ZoneOffset.UTC);

    private final OutputPathConfig outputPathConfig;
    private final ObjectMapper objectMapper;
    private final ImportedPaymentFullRepository paymentFullRepository;
    private final PaymentMatchResultFullRepository matchResultFullRepository;
    private final BillingAccountViewRepository billingAccountViewRepository;
    private final InputFileViewRepository inputFileViewRepository;
    private final OutputFileRepository outputFileRepository;

    public OutputFileGenerator(OutputPathConfig outputPathConfig,
                               ObjectMapper objectMapper,
                               ImportedPaymentFullRepository paymentFullRepository,
                               PaymentMatchResultFullRepository matchResultFullRepository,
                               BillingAccountViewRepository billingAccountViewRepository,
                               InputFileViewRepository inputFileViewRepository,
                               OutputFileRepository outputFileRepository) {
        this.outputPathConfig = outputPathConfig;
        this.objectMapper = objectMapper;
        this.paymentFullRepository = paymentFullRepository;
        this.matchResultFullRepository = matchResultFullRepository;
        this.billingAccountViewRepository = billingAccountViewRepository;
        this.inputFileViewRepository = inputFileViewRepository;
        this.outputFileRepository = outputFileRepository;
    }

    public OutputFile generate(UUID paymentId, UUID handoffRequestId) throws IOException {
        ImportedPaymentFull payment = paymentFullRepository.findById(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found: " + paymentId));

        PaymentMatchResultFull matchResult = matchResultFullRepository.findByPaymentId(paymentId)
                .orElseThrow(() -> new IllegalArgumentException("Match result not found for payment: " + paymentId));

        BillingAccountView billingAccount = billingAccountViewRepository
                .findById(matchResult.getBillingAccountId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Billing account not found: " + matchResult.getBillingAccountId()));

        String sourceFile = inputFileViewRepository.findById(payment.getInputFileId())
                .map(InputFileView::getFileName)
                .orElse(null);

        Instant now = Instant.now();
        String timestamp = FILENAME_FORMATTER.format(now);
        String fileName = paymentId + "_" + timestamp + ".json";
        Path basePath = Path.of(outputPathConfig.getBasePath());
        Files.createDirectories(basePath);
        Path finalPath = basePath.resolve(fileName);
        Path tempPath = basePath.resolve(fileName + ".tmp");

        String content = buildJson(handoffRequestId, payment, billingAccount, sourceFile, now);

        // Atomic write: write to .tmp then rename
        Files.writeString(tempPath, content);
        Files.move(tempPath, finalPath, StandardCopyOption.ATOMIC_MOVE);

        log.info("Output file written: {}", finalPath);

        OutputFile outputFile = new OutputFile();
        outputFile.setPaymentId(paymentId);
        outputFile.setFileName(fileName);
        outputFile.setFilePath(finalPath.toString());
        outputFile.setGenerationResult(GenerationResult.SUCCESS);
        return outputFileRepository.save(outputFile);
    }

    private String buildJson(UUID handoffRequestId, ImportedPaymentFull payment,
                              BillingAccountView billingAccount, String sourceFile,
                              Instant generatedAt) throws IOException {
        ObjectNode root = objectMapper.createObjectNode();
        root.put("handoff_request_id", handoffRequestId.toString());
        root.put("payment_id", payment.getId().toString());
        root.put("generated_at", generatedAt.toString());

        ObjectNode paymentNode = root.putObject("payment");
        paymentNode.put("source_profile", payment.getSourceProfile());
        paymentNode.put("source_payment_id", payment.getSourcePaymentId());
        paymentNode.put("payer_account_id", payment.getPayerAccountId());
        paymentNode.put("payer_iban", payment.getPayerIban());
        paymentNode.put("payer_tax_id", payment.getPayerTaxId());
        paymentNode.put("payer_name", payment.getPayerName());
        paymentNode.put("amount", payment.getAmount() != null ? payment.getAmount().toPlainString() : null);
        paymentNode.put("currency", payment.getCurrency());
        paymentNode.put("payment_date",
                payment.getPaymentDate() != null ? payment.getPaymentDate().toString() : null);
        paymentNode.put("source_file", sourceFile);

        ObjectNode billingNode = root.putObject("billing_account");
        billingNode.put("account_identifier", billingAccount.getAccountIdentifier());
        billingNode.put("iban", billingAccount.getIban());
        billingNode.put("tax_identifier", billingAccount.getTaxIdentifier());
        billingNode.put("customer_name", billingAccount.getCustomerName());

        return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(root);
    }
}

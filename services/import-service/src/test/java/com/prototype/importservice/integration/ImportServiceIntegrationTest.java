package com.prototype.importservice.integration;

import com.prototype.importservice.domain.*;
import com.prototype.importservice.service.ImportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
class ImportServiceIntegrationTest {

    @TempDir static Path tempDir;

    static Path bankplDir;
    static Path paypalDir;
    static Path custcanDir;

    @Autowired InputFileRepository inputFileRepository;
    @Autowired ImportedPaymentRepository paymentRepository;
    @Autowired ImportService importService;

    @DynamicPropertySource
    static void overrideProperties(DynamicPropertyRegistry registry) throws IOException {
        bankplDir = tempDir.resolve("bankpl");
        paypalDir = tempDir.resolve("paypal");
        custcanDir = tempDir.resolve("custcan");
        Files.createDirectories(bankplDir);
        Files.createDirectories(paypalDir);
        Files.createDirectories(custcanDir);
        registry.add("import.format-profiles.bankpl.base-path", bankplDir::toString);
        registry.add("import.format-profiles.paypal.base-path", paypalDir::toString);
        registry.add("import.format-profiles.custcan.base-path", custcanDir::toString);
    }

    @BeforeEach
    void cleanup() {
        paymentRepository.deleteAll();
        inputFileRepository.deleteAll();
    }

    @Test
    void importBankplFile_successfullyParsesValidRecords() throws Exception {
        Path csvFile = bankplDir.resolve("test_bankpl.csv");
        Files.writeString(csvFile, """
                id,payer_id,payer_name,amount,date,currency
                1001,ACC-001,John Smith,1234.56,2026-03-20,PLN
                1002,ACC-002,Jane Doe,500.00,2026-03-21,EUR
                """);

        InputFile inputFile = new InputFile();
        inputFile.setFileName("test_bankpl.csv");
        inputFile.setDirectoryPath(bankplDir.toString());
        inputFile.setFormatType("BANKPL");
        inputFile.setImportStatus("PENDING");
        inputFile = inputFileRepository.save(inputFile);

        InputFile result = importService.triggerImport(inputFile.getId(), "trace-test");

        assertThat(result.getImportStatus()).isEqualTo("COMPLETED");
        assertThat(result.getValidCount()).isEqualTo(2);
        assertThat(result.getInvalidCount()).isEqualTo(0);

        var payments = paymentRepository.findByInputFileIdOrderByCreatedAt(inputFile.getId());
        assertThat(payments).hasSize(2);
        assertThat(payments.get(0).getValidationStatus()).isEqualTo("VALID");
        assertThat(payments.get(0).getPayerAccountId()).isEqualTo("ACC-001");
    }

    @Test
    void importFile_partialSuccess_invalidRecordRejected() throws Exception {
        Path csvFile = bankplDir.resolve("partial.csv");
        Files.writeString(csvFile, """
                id,payer_id,payer_name,amount,date,currency
                1001,ACC-001,John Smith,1234.56,2026-03-20,PLN
                ,,,,,
                """);

        InputFile inputFile = new InputFile();
        inputFile.setFileName("partial.csv");
        inputFile.setDirectoryPath(bankplDir.toString());
        inputFile.setFormatType("BANKPL");
        inputFile.setImportStatus("PENDING");
        inputFile = inputFileRepository.save(inputFile);

        InputFile result = importService.triggerImport(inputFile.getId(), null);

        assertThat(result.getImportStatus()).isEqualTo("COMPLETED_PARTIAL");
        assertThat(result.getValidCount()).isEqualTo(1);
        assertThat(result.getInvalidCount()).isEqualTo(1);
    }

    @Test
    void duplicateImport_throwsDuplicateImportException() throws Exception {
        Path csvFile = bankplDir.resolve("dup.csv");
        Files.writeString(csvFile, "id,payer_id,payer_name,amount,date,currency\n1,ACC-1,Name,10.00,2026-01-01,PLN\n");

        InputFile inputFile = new InputFile();
        inputFile.setFileName("dup.csv");
        inputFile.setDirectoryPath(bankplDir.toString());
        inputFile.setFormatType("BANKPL");
        inputFile.setImportStatus("PENDING");
        inputFile = inputFileRepository.save(inputFile);

        importService.triggerImport(inputFile.getId(), null);

        // Reload
        InputFile refreshed = inputFileRepository.findById(inputFile.getId()).orElseThrow();
        assertThat(refreshed.getImportStatus()).isIn("COMPLETED", "COMPLETED_PARTIAL");

        InputFile finalInputFile = refreshed;
        assertThatThrownBy(() -> importService.triggerImport(finalInputFile.getId(), null))
                .isInstanceOf(ImportService.DuplicateImportException.class);
    }

    @Test
    void importPaypalFile_parsesIbanCorrectly() throws Exception {
        Path csvFile = paypalDir.resolve("test_paypal.csv");
        Files.writeString(csvFile, """
                id,date,iban,payer_name,amount
                PP-001,2026-03-20,PL10105000997603123456789123,Alice,200.00
                """);

        InputFile inputFile = new InputFile();
        inputFile.setFileName("test_paypal.csv");
        inputFile.setDirectoryPath(paypalDir.toString());
        inputFile.setFormatType("PAYPAL");
        inputFile.setImportStatus("PENDING");
        inputFile = inputFileRepository.save(inputFile);

        importService.triggerImport(inputFile.getId(), null);

        var payments = paymentRepository.findByInputFileIdOrderByCreatedAt(inputFile.getId());
        assertThat(payments).hasSize(1);
        assertThat(payments.getFirst().getPayerIban()).isEqualTo("PL10105000997603123456789123");
    }

    @Test
    void importCustcanFile_parsesTaxIdCorrectly() throws Exception {
        Path csvFile = custcanDir.resolve("test_custcan.csv");
        Files.writeString(csvFile, """
                id,date,taxId,amount
                CC-001,2026-03-20,123-456-78-90,300.00
                """);

        InputFile inputFile = new InputFile();
        inputFile.setFileName("test_custcan.csv");
        inputFile.setDirectoryPath(custcanDir.toString());
        inputFile.setFormatType("CUSTCAN");
        inputFile.setImportStatus("PENDING");
        inputFile = inputFileRepository.save(inputFile);

        importService.triggerImport(inputFile.getId(), null);

        var payments = paymentRepository.findByInputFileIdOrderByCreatedAt(inputFile.getId());
        assertThat(payments).hasSize(1);
        assertThat(payments.getFirst().getPayerTaxId()).isEqualTo("1234567890");
    }
}

package com.prototype.handoffservice.integration;

import com.prototype.handoffservice.domain.*;
import com.prototype.handoffservice.service.EligibilityChecker;
import com.prototype.handoffservice.service.HandoffService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@Testcontainers
@SpringBootTest
class HandoffServiceIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:14-alpine")
                    .withDatabaseName("payment_billing_db");

    @TempDir
    static Path outputDir;

    @DynamicPropertySource
    static void configureDataSource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.flyway.baseline-on-migrate", () -> "true");
        registry.add("spring.flyway.baseline-version", () -> "2");
        registry.add("handoff.output.base-path", outputDir::toString);
    }

    @Autowired
    HandoffService handoffService;

    @Autowired
    HandoffRequestRepository handoffRequestRepository;

    @Autowired
    OutputFileRepository outputFileRepository;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @BeforeEach
    void clearDb() {
        handoffRequestRepository.deleteAll();
        outputFileRepository.deleteAll();
        jdbcTemplate.execute("DELETE FROM payment_match_results");
        jdbcTemplate.execute("DELETE FROM billing_accounts");
        jdbcTemplate.execute("DELETE FROM imported_payments");
        jdbcTemplate.execute("DELETE FROM input_files");
    }

    private UUID insertInputFile() {
        UUID fileId = UUID.randomUUID();
        jdbcTemplate.update("""
            INSERT INTO input_files (id, file_name, directory_path, import_status, format_type, created_at, updated_at)
            VALUES (?, 'test.csv', '/data', 'COMPLETED', 'BANKPL', now(), now())
            """, fileId);
        return fileId;
    }

    private UUID insertPayment(UUID fileId, String validationStatus, String lifecycleStatus) {
        UUID paymentId = UUID.randomUUID();
        jdbcTemplate.update("""
            INSERT INTO imported_payments
              (id, input_file_id, source_profile, source_payment_id, payer_account_id,
               amount, currency, validation_status, lifecycle_status, created_at, updated_at)
            VALUES (?, ?, 'BANKPL', 'SRC-001', 'BA-001', 100.00, 'PLN', ?, ?, now(), now())
            """, paymentId, fileId, validationStatus, lifecycleStatus);
        return paymentId;
    }

    private UUID insertBillingAccount() {
        UUID accountId = UUID.randomUUID();
        jdbcTemplate.update("""
            INSERT INTO billing_accounts
              (id, account_identifier, iban, tax_identifier, status, created_at, updated_at)
            VALUES (?, 'BA-001', 'PL10105000997603123456789123', '1234567890', 'ACTIVE', now(), now())
            """, accountId);
        return accountId;
    }

    private void insertMatchResult(UUID paymentId, UUID billingAccountId, String matchStatus) {
        jdbcTemplate.update("""
            INSERT INTO payment_match_results
              (id, payment_id, billing_account_id, match_status, created_at, updated_at)
            VALUES (?, ?, ?, ?, now(), now())
            """, UUID.randomUUID(), paymentId, billingAccountId, matchStatus);
    }

    @Test
    void eligiblePaymentHandoffSucceeds() throws Exception {
        UUID fileId = insertInputFile();
        UUID paymentId = insertPayment(fileId, "VALID", "IMPORTED");
        UUID accountId = insertBillingAccount();
        insertMatchResult(paymentId, accountId, "MATCHED");

        HandoffService.HandoffOutcome outcome = handoffService.requestHandoff(paymentId);

        assertThat(outcome.eligible()).isTrue();
        assertThat(outcome.outputFile()).isNotNull();
        assertThat(outcome.outputFile().getFilePath()).contains(paymentId.toString());
        assertThat(Path.of(outcome.outputFile().getFilePath())).exists();
    }

    @Test
    void invalidPaymentIsRejectedWithE1() {
        UUID fileId = insertInputFile();
        UUID paymentId = insertPayment(fileId, "INVALID", "IMPORTED");
        UUID accountId = insertBillingAccount();
        insertMatchResult(paymentId, accountId, "MATCHED");

        HandoffService.HandoffOutcome outcome = handoffService.requestHandoff(paymentId);

        assertThat(outcome.eligible()).isFalse();
        assertThat(outcome.failedRules()).contains("E1");

        HandoffRequest saved = handoffRequestRepository.findByPaymentId(paymentId).get(0);
        assertThat(saved.getExecutionStatus()).isEqualTo(ExecutionStatus.SKIPPED);
    }

    @Test
    void unmatchedPaymentIsRejectedWithE3() {
        UUID fileId = insertInputFile();
        UUID paymentId = insertPayment(fileId, "VALID", "IMPORTED");

        HandoffService.HandoffOutcome outcome = handoffService.requestHandoff(paymentId);

        assertThat(outcome.eligible()).isFalse();
        assertThat(outcome.failedRules()).contains("E3");
    }

    @Test
    void alreadyHandedOffPaymentIsRejectedWithE2AndE4() {
        UUID fileId = insertInputFile();
        UUID paymentId = insertPayment(fileId, "VALID", "HANDED_OFF");
        UUID accountId = insertBillingAccount();
        insertMatchResult(paymentId, accountId, "MATCHED");

        // Insert a prior successful handoff request
        jdbcTemplate.update("""
            INSERT INTO handoff_requests
              (id, payment_id, requested_at, eligibility_result, execution_status, created_at, updated_at)
            VALUES (?, ?, now(), 'ELIGIBLE', 'SUCCESS', now(), now())
            """, UUID.randomUUID(), paymentId);

        HandoffService.HandoffOutcome outcome = handoffService.requestHandoff(paymentId);

        assertThat(outcome.eligible()).isFalse();
        assertThat(outcome.failedRules()).contains("E2");
        assertThat(outcome.failedRules()).contains("E4");
        assertThat(outcome.request().getExecutionStatus()).isEqualTo(ExecutionStatus.SKIPPED);
    }

    @Test
    void reRequestingHandoffRecordsNewAttemptForAudit() {
        UUID fileId = insertInputFile();
        UUID paymentId = insertPayment(fileId, "INVALID", "IMPORTED");

        handoffService.requestHandoff(paymentId);
        handoffService.requestHandoff(paymentId);

        List<HandoffRequest> requests = handoffRequestRepository.findByPaymentId(paymentId);
        assertThat(requests).hasSize(2);
    }

    @Test
    void paymentNotFoundThrowsException() {
        UUID nonExistentId = UUID.randomUUID();
        assertThatThrownBy(() -> handoffService.requestHandoff(nonExistentId))
                .isInstanceOf(EligibilityChecker.PaymentNotFoundException.class);
    }
}

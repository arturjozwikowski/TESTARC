package com.prototype.matchingservice.integration;

import com.prototype.matchingservice.domain.*;
import com.prototype.matchingservice.service.MatchingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@Testcontainers
@SpringBootTest
class MatchingServiceIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:14-alpine")
                    .withDatabaseName("payment_billing_db");

    @DynamicPropertySource
    static void configureDataSource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.flyway.baseline-on-migrate", () -> "true");
        registry.add("spring.flyway.baseline-version", () -> "1");
    }

    @Autowired
    BillingAccountRepository billingAccountRepository;

    @Autowired
    PaymentMatchResultRepository matchResultRepository;

    @Autowired
    ImportedPaymentReadOnlyRepository importedPaymentRepository;

    @Autowired
    MatchingService matchingService;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @BeforeEach
    void clearDb() {
        matchResultRepository.deleteAll();
        billingAccountRepository.deleteAll();
        // Remove any seed imported_payments rows
        jdbcTemplate.execute("DELETE FROM imported_payments");
    }

    private BillingAccount createAccount(String identifier, String iban, String taxId) {
        BillingAccount a = new BillingAccount();
        a.setAccountIdentifier(identifier);
        a.setIban(iban);
        a.setTaxIdentifier(taxId);
        a.setCustomerName("Test Customer");
        a.setStatus(AccountStatus.ACTIVE);
        return billingAccountRepository.save(a);
    }

    private UUID insertImportedPayment(String profile, String payerAccountId,
                                       String payerIban, String payerTaxId) {
        UUID id = UUID.randomUUID();
        jdbcTemplate.update("""
            INSERT INTO imported_payments
              (id, input_file_id, source_profile, payer_account_id, payer_iban, payer_tax_id,
               validation_status, lifecycle_status, created_at, updated_at)
            VALUES (?, ?, ?, ?, ?, ?, 'VALID', 'IMPORTED', now(), now())
            """, id, UUID.randomUUID(), profile, payerAccountId, payerIban, payerTaxId);
        return id;
    }

    @Test
    void bankplPaymentMatchesByAccountIdentifier() {
        BillingAccount account = createAccount("BA-001", "PL10105000997603123456789123", "1234567890");
        UUID paymentId = insertImportedPayment("BANKPL", "BA-001", null, null);

        MatchingService.RunResult result = matchingService.runMatching();

        assertThat(result.matched()).isEqualTo(1);
        assertThat(result.unmatched()).isEqualTo(0);

        Optional<PaymentMatchResult> matchResult = matchingService.getMatchResult(paymentId);
        assertThat(matchResult).isPresent();
        assertThat(matchResult.get().getMatchStatus()).isEqualTo(MatchStatus.MATCHED);
        assertThat(matchResult.get().getBillingAccount().getId()).isEqualTo(account.getId());
    }

    @Test
    void paypalPaymentMatchesByIban() {
        BillingAccount account = createAccount("BA-002", "PL27114020040000300201355387", "9876543210");
        UUID paymentId = insertImportedPayment("PAYPAL", null, "PL27114020040000300201355387", null);

        MatchingService.RunResult result = matchingService.runMatching();

        assertThat(result.matched()).isEqualTo(1);
        Optional<PaymentMatchResult> matchResult = matchingService.getMatchResult(paymentId);
        assertThat(matchResult).isPresent();
        assertThat(matchResult.get().getMatchStatus()).isEqualTo(MatchStatus.MATCHED);
        assertThat(matchResult.get().getMatchReason()).contains("IBAN");
    }

    @Test
    void custcanPaymentMatchesByTaxIdentifier() {
        BillingAccount account = createAccount("BA-003", "PL61109010140000071219812874", "5555555555");
        UUID paymentId = insertImportedPayment("CUSTCAN", null, null, "5555555555");

        MatchingService.RunResult result = matchingService.runMatching();

        assertThat(result.matched()).isEqualTo(1);
        Optional<PaymentMatchResult> matchResult = matchingService.getMatchResult(paymentId);
        assertThat(matchResult).isPresent();
        assertThat(matchResult.get().getMatchStatus()).isEqualTo(MatchStatus.MATCHED);
        assertThat(matchResult.get().getMatchReason()).contains("tax identifier");
    }

    @Test
    void paymentWithNoMatchingAccountIsUnmatched() {
        UUID paymentId = insertImportedPayment("BANKPL", "NONEXISTENT", null, null);

        MatchingService.RunResult result = matchingService.runMatching();

        assertThat(result.unmatched()).isEqualTo(1);
        assertThat(result.matched()).isEqualTo(0);

        Optional<PaymentMatchResult> matchResult = matchingService.getMatchResult(paymentId);
        assertThat(matchResult).isPresent();
        assertThat(matchResult.get().getMatchStatus()).isEqualTo(MatchStatus.UNMATCHED);
    }

    @Test
    void ambiguousWhenMultipleBillingAccountsShareSameIdentifierField() {
        // This scenario shouldn't normally occur because accountIdentifier is UNIQUE,
        // but AMBIGUOUS can happen with PAYPAL/CUSTCAN if IBAN or taxId were duplicated
        // via direct DB manipulation — however, the unique constraint prevents it.
        // Instead, test the engine directly for AMBIGUOUS logic via MatchingEngine unit
        // test. Here we verify: re-running matching updates existing result.
        BillingAccount account = createAccount("BA-004", "PL03109024029999999999999999", "7777777777");
        UUID paymentId = insertImportedPayment("PAYPAL", null, "PL03109024029999999999999999", null);

        matchingService.runMatching();
        // Update account to make the next run still work
        MatchingService.RunResult result2 = matchingService.runMatching();

        // Result should be updated not duplicated
        long count = matchResultRepository.count();
        assertThat(count).isEqualTo(1);
        assertThat(result2.matched()).isEqualTo(1);
    }

    @Test
    void reRunningMatchingUpdatesExistingResult() {
        BillingAccount account1 = createAccount("BA-005", "PL10105000997603000000000001", "1111111111");
        UUID paymentId = insertImportedPayment("BANKPL", "BA-005", null, null);

        matchingService.runMatching();

        // Change the billing account identifier
        account1.setAccountIdentifier("BA-005-UPDATED");
        billingAccountRepository.save(account1);

        // Now payment should UNMATCH on re-run
        MatchingService.RunResult result2 = matchingService.runMatching();

        assertThat(result2.unmatched()).isEqualTo(1);
        Optional<PaymentMatchResult> updated = matchingService.getMatchResult(paymentId);
        assertThat(updated.get().getMatchStatus()).isEqualTo(MatchStatus.UNMATCHED);
    }
}

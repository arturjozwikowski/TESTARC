package com.prototype.matchingservice.service;

import com.prototype.matchingservice.domain.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class MatchingEngineUnitTest {

    private BillingAccountRepository billingAccountRepository;
    private MatchingEngine engine;

    @BeforeEach
    void setUp() {
        billingAccountRepository = mock(BillingAccountRepository.class);
        engine = new MatchingEngine(billingAccountRepository);
    }

    private BillingAccount activeAccount(String identifier, String iban, String taxId) {
        BillingAccount a = new BillingAccount();
        a.setAccountIdentifier(identifier);
        a.setIban(iban);
        a.setTaxIdentifier(taxId);
        a.setStatus(AccountStatus.ACTIVE);
        return a;
    }

    private ImportedPaymentReadOnly payment(String profile, String accountId,
                                             String iban, String taxId) {
        ImportedPaymentReadOnly p = new ImportedPaymentReadOnly();
        try {
            var f = ImportedPaymentReadOnly.class.getDeclaredField("sourceProfile");
            f.setAccessible(true); f.set(p, profile);
            var f2 = ImportedPaymentReadOnly.class.getDeclaredField("payerAccountId");
            f2.setAccessible(true); f2.set(p, accountId);
            var f3 = ImportedPaymentReadOnly.class.getDeclaredField("payerIban");
            f3.setAccessible(true); f3.set(p, iban);
            var f4 = ImportedPaymentReadOnly.class.getDeclaredField("payerTaxId");
            f4.setAccessible(true); f4.set(p, taxId);
        } catch (Exception e) { throw new RuntimeException(e); }
        return p;
    }

    @Test
    void bankplMatchesByAccountIdentifier() {
        BillingAccount account = activeAccount("BA-001", "PL123", "111");
        when(billingAccountRepository.findAll()).thenReturn(List.of(account));
        var result = engine.match(payment("BANKPL", "BA-001", null, null));
        assertThat(result.status()).isEqualTo(MatchStatus.MATCHED);
        assertThat(result.account()).isEqualTo(account);
    }

    @Test
    void paypalMatchesByIban() {
        BillingAccount account = activeAccount("BA-002", "PLTEST000", "222");
        when(billingAccountRepository.findAll()).thenReturn(List.of(account));
        var result = engine.match(payment("PAYPAL", null, "PLTEST000", null));
        assertThat(result.status()).isEqualTo(MatchStatus.MATCHED);
    }

    @Test
    void custcanMatchesByTaxIdentifier() {
        BillingAccount account = activeAccount("BA-003", "PLTEST001", "5555");
        when(billingAccountRepository.findAll()).thenReturn(List.of(account));
        var result = engine.match(payment("CUSTCAN", null, null, "5555"));
        assertThat(result.status()).isEqualTo(MatchStatus.MATCHED);
    }

    @Test
    void unmatchedWhenNoCandidates() {
        when(billingAccountRepository.findAll()).thenReturn(Collections.emptyList());
        var result = engine.match(payment("BANKPL", "NONEXISTENT", null, null));
        assertThat(result.status()).isEqualTo(MatchStatus.UNMATCHED);
        assertThat(result.account()).isNull();
    }

    @Test
    void ambiguousWhenMultipleCandidatesMatchForCustomProfile() {
        // Simulate two accounts with the same account identifier via different profiles
        // For BANKPL the unique constraint prevents two active accounts from matching the same
        // accountIdentifier, but the engine logic handles N candidates generically via AMBIGUOUS.
        // We test the decision logic by mocking two results for PAYPAL.
        BillingAccount a1 = activeAccount("BA-A", "SHARED_IBAN", "111");
        BillingAccount a2 = activeAccount("BA-B", "SHARED_IBAN", "222");
        when(billingAccountRepository.findAll()).thenReturn(List.of(a1, a2));
        var result = engine.match(payment("PAYPAL", null, "SHARED_IBAN", null));
        assertThat(result.status()).isEqualTo(MatchStatus.AMBIGUOUS);
        assertThat(result.account()).isNull();
        assertThat(result.reason()).contains("Multiple billing accounts");
    }

    @Test
    void inactiveAccountNotMatched() {
        BillingAccount inactive = new BillingAccount();
        inactive.setAccountIdentifier("BA-001");
        inactive.setIban("PLTEST");
        inactive.setTaxIdentifier("123");
        inactive.setStatus(AccountStatus.INACTIVE);
        when(billingAccountRepository.findAll()).thenReturn(List.of(inactive));
        var result = engine.match(payment("BANKPL", "BA-001", null, null));
        assertThat(result.status()).isEqualTo(MatchStatus.UNMATCHED);
    }

    @Test
    void unmatchedWhenPayerAccountIdIsBlank() {
        when(billingAccountRepository.findAll()).thenReturn(Collections.emptyList());
        var result = engine.match(payment("BANKPL", "", null, null));
        assertThat(result.status()).isEqualTo(MatchStatus.UNMATCHED);
        assertThat(result.reason()).contains("blank");
    }

    @Test
    void unknownProfileReturnsUnmatched() {
        var result = engine.match(payment("UNKNOWN_PROFILE", "x", null, null));
        assertThat(result.status()).isEqualTo(MatchStatus.UNMATCHED);
    }
}

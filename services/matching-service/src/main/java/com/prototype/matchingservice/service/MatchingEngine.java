package com.prototype.matchingservice.service;

import com.prototype.matchingservice.domain.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Profile-aware matching logic.
 * BANKPL → payerAccountId vs accountIdentifier
 * PAYPAL → payerIban vs iban
 * CUSTCAN → payerTaxId vs taxIdentifier
 * Produces MATCHED (exactly one), UNMATCHED (zero), or AMBIGUOUS (more than one).
 */
@Component
public class MatchingEngine {

    private static final Logger log = LoggerFactory.getLogger(MatchingEngine.class);

    private final BillingAccountRepository billingAccountRepository;

    public MatchingEngine(BillingAccountRepository billingAccountRepository) {
        this.billingAccountRepository = billingAccountRepository;
    }

    public record MatchDecision(MatchStatus status, BillingAccount account, String reason) {}

    public MatchDecision match(ImportedPaymentReadOnly payment) {
        String profile = payment.getSourceProfile();
        if (profile == null) {
            return new MatchDecision(MatchStatus.UNMATCHED, null, "No source profile on payment");
        }
        return switch (profile.toUpperCase()) {
            case "BANKPL" -> matchByAccountIdentifier(payment.getPayerAccountId());
            case "PAYPAL" -> matchByIban(payment.getPayerIban());
            case "CUSTCAN" -> matchByTaxIdentifier(payment.getPayerTaxId());
            default -> new MatchDecision(MatchStatus.UNMATCHED, null,
                    "Unsupported source profile: " + profile);
        };
    }

    private MatchDecision matchByAccountIdentifier(String payerAccountId) {
        if (payerAccountId == null || payerAccountId.isBlank()) {
            return new MatchDecision(MatchStatus.UNMATCHED, null, "payerAccountId is blank");
        }
        List<BillingAccount> candidates = billingAccountRepository.findAll().stream()
                .filter(a -> a.getStatus() == AccountStatus.ACTIVE)
                .filter(a -> payerAccountId.equals(a.getAccountIdentifier()))
                .toList();
        return decide(candidates, "account identifier: " + payerAccountId);
    }

    private MatchDecision matchByIban(String iban) {
        if (iban == null || iban.isBlank()) {
            return new MatchDecision(MatchStatus.UNMATCHED, null, "payerIban is blank");
        }
        List<BillingAccount> candidates = billingAccountRepository.findAll().stream()
                .filter(a -> a.getStatus() == AccountStatus.ACTIVE)
                .filter(a -> iban.equals(a.getIban()))
                .toList();
        return decide(candidates, "IBAN: " + iban);
    }

    private MatchDecision matchByTaxIdentifier(String taxId) {
        if (taxId == null || taxId.isBlank()) {
            return new MatchDecision(MatchStatus.UNMATCHED, null, "payerTaxId is blank");
        }
        List<BillingAccount> candidates = billingAccountRepository.findAll().stream()
                .filter(a -> a.getStatus() == AccountStatus.ACTIVE)
                .filter(a -> taxId.equals(a.getTaxIdentifier()))
                .toList();
        return decide(candidates, "tax identifier: " + taxId);
    }

    private MatchDecision decide(List<BillingAccount> candidates, String matchKey) {
        if (candidates.isEmpty()) {
            return new MatchDecision(MatchStatus.UNMATCHED, null,
                    "No billing account found for " + matchKey);
        }
        if (candidates.size() == 1) {
            return new MatchDecision(MatchStatus.MATCHED, candidates.get(0),
                    "Matched on " + matchKey);
        }
        // More than one candidate → AMBIGUOUS (ordinary outcome per spec)
        return new MatchDecision(MatchStatus.AMBIGUOUS, null,
                "Multiple billing accounts found for " + matchKey + " (" + candidates.size() + " candidates)");
    }
}

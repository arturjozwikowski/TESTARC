package com.prototype.handoffservice.service;

import com.prototype.handoffservice.domain.*;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Evaluates handoff eligibility rules E1-E4.
 *
 * E1: validation_status = 'VALID'
 * E2: lifecycle_status != 'HANDED_OFF'
 * E3: payment_match_results row exists with match_status = 'MATCHED'
 * E4: No handoff_requests row with execution_status = 'SUCCESS' for this payment
 */
@Component
public class EligibilityChecker {

    private final ImportedPaymentViewRepository importedPaymentViewRepository;
    private final PaymentMatchResultViewRepository matchResultViewRepository;
    private final HandoffRequestRepository handoffRequestRepository;

    public EligibilityChecker(ImportedPaymentViewRepository importedPaymentViewRepository,
                               PaymentMatchResultViewRepository matchResultViewRepository,
                               HandoffRequestRepository handoffRequestRepository) {
        this.importedPaymentViewRepository = importedPaymentViewRepository;
        this.matchResultViewRepository = matchResultViewRepository;
        this.handoffRequestRepository = handoffRequestRepository;
    }

    public record EligibilityCheckResult(boolean eligible, List<String> failedRules, List<String> reasons) {}

    public record EligibilityCheckWithPayment(EligibilityCheckResult checkResult,
                                               ImportedPaymentView payment) {}

    public EligibilityCheckWithPayment check(UUID paymentId) {
        Optional<ImportedPaymentView> paymentOpt = importedPaymentViewRepository.findById(paymentId);
        if (paymentOpt.isEmpty()) {
            throw new PaymentNotFoundException("Payment not found: " + paymentId);
        }
        ImportedPaymentView payment = paymentOpt.get();

        List<String> failedRules = new ArrayList<>();
        List<String> reasons = new ArrayList<>();

        // E1: validation_status = VALID
        if (!"VALID".equals(payment.getValidationStatus())) {
            failedRules.add("E1");
            reasons.add("Payment has not passed validation (status: " + payment.getValidationStatus() + ")");
        }

        // E2: lifecycle_status != HANDED_OFF
        if ("HANDED_OFF".equals(payment.getLifecycleStatus())) {
            failedRules.add("E2");
            reasons.add("Payment has already been handed off");
        }

        // E3: match result with MATCHED status exists
        Optional<PaymentMatchResultView> matchResult = matchResultViewRepository.findByPaymentId(paymentId);
        if (matchResult.isEmpty() || !"MATCHED".equals(matchResult.get().getMatchStatus())) {
            failedRules.add("E3");
            String matchStatus = matchResult.map(PaymentMatchResultView::getMatchStatus).orElse("NONE");
            reasons.add("Payment is not matched to a billing account (match status: " + matchStatus + ")");
        }

        // E4: no successful handoff already exists
        long successfulHandoffs = handoffRequestRepository.countSuccessfulByPaymentId(paymentId);
        if (successfulHandoffs > 0) {
            failedRules.add("E4");
            reasons.add("A successful handoff already exists for this payment");
        }

        boolean eligible = failedRules.isEmpty();
        return new EligibilityCheckWithPayment(
                new EligibilityCheckResult(eligible, failedRules, reasons),
                payment);
    }

    public static class PaymentNotFoundException extends RuntimeException {
        public PaymentNotFoundException(String msg) { super(msg); }
    }
}

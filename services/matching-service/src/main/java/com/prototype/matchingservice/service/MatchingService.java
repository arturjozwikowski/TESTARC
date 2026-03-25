package com.prototype.matchingservice.service;

import com.prototype.matchingservice.domain.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class MatchingService {

    private static final Logger log = LoggerFactory.getLogger(MatchingService.class);

    private final ImportedPaymentReadOnlyRepository importedPaymentRepository;
    private final PaymentMatchResultRepository matchResultRepository;
    private final MatchingEngine matchingEngine;

    public MatchingService(ImportedPaymentReadOnlyRepository importedPaymentRepository,
                           PaymentMatchResultRepository matchResultRepository,
                           MatchingEngine matchingEngine) {
        this.importedPaymentRepository = importedPaymentRepository;
        this.matchResultRepository = matchResultRepository;
        this.matchingEngine = matchingEngine;
    }

    public record RunResult(Instant executedAt, int totalPaymentsEvaluated,
                            int matched, int unmatched, int ambiguous) {}

    @Transactional
    public RunResult runMatching() {
        List<ImportedPaymentReadOnly> payments = importedPaymentRepository.findEligibleForMatching();
        int matched = 0, unmatched = 0, ambiguous = 0;

        for (ImportedPaymentReadOnly payment : payments) {
            MatchingEngine.MatchDecision decision = matchingEngine.match(payment);

            PaymentMatchResult result = matchResultRepository.findByPaymentId(payment.getId())
                    .orElseGet(PaymentMatchResult::new);
            result.setPaymentId(payment.getId());
            result.setMatchStatus(decision.status());
            result.setMatchReason(decision.reason());
            result.setBillingAccount(decision.account());
            result.setMatchedAt(decision.status() == MatchStatus.MATCHED ? Instant.now() : null);
            matchResultRepository.save(result);

            switch (decision.status()) {
                case MATCHED -> matched++;
                case UNMATCHED -> unmatched++;
                case AMBIGUOUS -> ambiguous++;
            }
        }
        log.info("Matching run complete: total={}, matched={}, unmatched={}, ambiguous={}",
                payments.size(), matched, unmatched, ambiguous);
        return new RunResult(Instant.now(), payments.size(), matched, unmatched, ambiguous);
    }

    public Optional<PaymentMatchResult> getMatchResult(UUID paymentId) {
        return matchResultRepository.findByPaymentId(paymentId);
    }
}

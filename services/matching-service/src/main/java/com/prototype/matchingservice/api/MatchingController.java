package com.prototype.matchingservice.api;

import com.prototype.matchingservice.domain.MatchStatus;
import com.prototype.matchingservice.domain.PaymentMatchResult;
import com.prototype.matchingservice.service.MatchingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/matching")
public class MatchingController {

    private final MatchingService matchingService;

    public MatchingController(MatchingService matchingService) {
        this.matchingService = matchingService;
    }

    record RunResultDto(Instant executedAt, int totalPaymentsEvaluated,
                        int matched, int unmatched, int ambiguous) {}

    record MatchResultDto(UUID id, UUID paymentId, UUID billingAccountId,
                          String billingAccountIdentifier, String matchStatus,
                          String matchReason, Instant matchedAt,
                          Instant createdAt, Instant updatedAt) {}

    @PostMapping("/run")
    public ResponseEntity<RunResultDto> run() {
        MatchingService.RunResult result = matchingService.runMatching();
        return ResponseEntity.ok(new RunResultDto(
                result.executedAt(), result.totalPaymentsEvaluated(),
                result.matched(), result.unmatched(), result.ambiguous()));
    }

    @GetMapping("/results/{paymentId}")
    public ResponseEntity<?> getResult(@PathVariable UUID paymentId) {
        return matchingService.getMatchResult(paymentId)
                .<ResponseEntity<?>>map(r -> ResponseEntity.ok(toDto(r)))
                .orElse(ResponseEntity.status(404).body(
                        Map.of("error", "NOT_FOUND",
                               "message", "No match result exists for payment: " + paymentId)));
    }

    private MatchResultDto toDto(PaymentMatchResult r) {
        return new MatchResultDto(
                r.getId(), r.getPaymentId(),
                r.getBillingAccount() != null ? r.getBillingAccount().getId() : null,
                r.getBillingAccount() != null ? r.getBillingAccount().getAccountIdentifier() : null,
                r.getMatchStatus().name(), r.getMatchReason(), r.getMatchedAt(),
                r.getCreatedAt(), r.getUpdatedAt());
    }
}

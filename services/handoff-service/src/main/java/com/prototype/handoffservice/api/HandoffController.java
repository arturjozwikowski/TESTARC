package com.prototype.handoffservice.api;

import com.prototype.handoffservice.domain.*;
import com.prototype.handoffservice.service.EligibilityChecker;
import com.prototype.handoffservice.service.HandoffService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/handoffs")
public class HandoffController {

    private final HandoffService handoffService;

    public HandoffController(HandoffService handoffService) {
        this.handoffService = handoffService;
    }

    record OutputFileSummaryDto(UUID id, String fileName, String filePath, Instant createdAt) {}

    record HandoffDetailDto(UUID handoffRequestId, UUID paymentId, Instant requestedAt,
                             String eligibilityResult, String eligibilityReason,
                             String executionStatus, OutputFileSummaryDto outputFile,
                             Instant createdAt, Instant updatedAt) {}

    record HandoffSummaryDto(UUID handoffRequestId, UUID paymentId, Instant requestedAt,
                              String eligibilityResult, String executionStatus,
                              UUID outputFileId) {}

    record HandoffRequest(UUID paymentId) {}

    @PostMapping
    public ResponseEntity<?> requestHandoff(@RequestBody HandoffRequest body) {
        if (body.paymentId() == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "VALIDATION_ERROR", "message", "paymentId is required"));
        }
        try {
            HandoffService.HandoffOutcome outcome = handoffService.requestHandoff(body.paymentId());
            if (!outcome.eligible()) {
                return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(Map.of(
                        "handoffRequestId", outcome.request().getId(),
                        "paymentId", outcome.request().getPaymentId(),
                        "requestedAt", outcome.request().getRequestedAt(),
                        "eligible", false,
                        "failedRules", outcome.failedRules(),
                        "reasons", outcome.reasons(),
                        "executionStatus", ExecutionStatus.SKIPPED.name()
                ));
            }
            OutputFileSummaryDto outDto = toOutDto(outcome.outputFile());
            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                    "handoffRequestId", outcome.request().getId(),
                    "paymentId", outcome.request().getPaymentId(),
                    "requestedAt", outcome.request().getRequestedAt(),
                    "eligibilityResult", EligibilityResult.ELIGIBLE.name(),
                    "executionStatus", ExecutionStatus.SUCCESS.name(),
                    "outputFile", outDto
            ));
        } catch (EligibilityChecker.PaymentNotFoundException e) {
            return ResponseEntity.status(404)
                    .body(Map.of("error", "NOT_FOUND", "message", e.getMessage()));
        } catch (HandoffService.OutputWriteException e) {
            return ResponseEntity.status(500).body(Map.of(
                    "handoffRequestId", e.getRequest().getId(),
                    "paymentId", e.getRequest().getPaymentId(),
                    "requestedAt", e.getRequest().getRequestedAt(),
                    "eligibilityResult", EligibilityResult.ELIGIBLE.name(),
                    "executionStatus", ExecutionStatus.FAILED.name(),
                    "error", "OUTPUT_WRITE_FAILED",
                    "message", e.getMessage()
            ));
        }
    }

    @GetMapping("/{handoffRequestId}")
    public ResponseEntity<?> getOne(@PathVariable UUID handoffRequestId) {
        return handoffService.findById(handoffRequestId)
                .<ResponseEntity<?>>map(r -> ResponseEntity.ok(toDetailDto(r)))
                .orElse(ResponseEntity.status(404)
                        .body(Map.of("error", "NOT_FOUND", "message", "Handoff request not found: " + handoffRequestId)));
    }

    @GetMapping
    public ResponseEntity<List<HandoffSummaryDto>> list(
            @RequestParam(required = false) UUID paymentId,
            @RequestParam(required = false) String executionStatus) {
        ExecutionStatus statusFilter = null;
        if (executionStatus != null) {
            try {
                statusFilter = ExecutionStatus.valueOf(executionStatus.toUpperCase());
            } catch (IllegalArgumentException e) {
                return ResponseEntity.badRequest().build();
            }
        }
        List<com.prototype.handoffservice.domain.HandoffRequest> requests =
                handoffService.listFiltered(paymentId, statusFilter);
        return ResponseEntity.ok(requests.stream().map(this::toSummaryDto).toList());
    }

    @GetMapping("/eligibility/{paymentId}")
    public ResponseEntity<?> checkEligibility(@PathVariable UUID paymentId) {
        try {
            EligibilityChecker.EligibilityCheckResult result = handoffService.checkEligibility(paymentId);
            return ResponseEntity.ok(Map.of(
                    "paymentId", paymentId,
                    "eligible", result.eligible(),
                    "failedRules", result.failedRules(),
                    "reasons", result.reasons()
            ));
        } catch (EligibilityChecker.PaymentNotFoundException e) {
            return ResponseEntity.status(404)
                    .body(Map.of("error", "NOT_FOUND", "message", e.getMessage()));
        }
    }

    private HandoffDetailDto toDetailDto(com.prototype.handoffservice.domain.HandoffRequest r) {
        OutputFileSummaryDto outDto = r.getOutputFile() != null ? toOutDto(r.getOutputFile()) : null;
        return new HandoffDetailDto(r.getId(), r.getPaymentId(), r.getRequestedAt(),
                r.getEligibilityResult().name(), r.getEligibilityReason(),
                r.getExecutionStatus().name(), outDto, r.getCreatedAt(), r.getUpdatedAt());
    }

    private HandoffSummaryDto toSummaryDto(com.prototype.handoffservice.domain.HandoffRequest r) {
        UUID outId = r.getOutputFile() != null ? r.getOutputFile().getId() : null;
        return new HandoffSummaryDto(r.getId(), r.getPaymentId(), r.getRequestedAt(),
                r.getEligibilityResult().name(), r.getExecutionStatus().name(), outId);
    }

    private OutputFileSummaryDto toOutDto(OutputFile f) {
        return new OutputFileSummaryDto(f.getId(), f.getFileName(), f.getFilePath(), f.getCreatedAt());
    }
}

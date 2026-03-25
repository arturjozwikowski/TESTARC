package com.prototype.handoffservice.service;

import com.prototype.handoffservice.domain.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class HandoffService {

    private static final Logger log = LoggerFactory.getLogger(HandoffService.class);

    private final EligibilityChecker eligibilityChecker;
    private final OutputFileGenerator outputFileGenerator;
    private final HandoffRequestRepository handoffRequestRepository;
    private final OutputFileRepository outputFileRepository;

    public HandoffService(EligibilityChecker eligibilityChecker,
                          OutputFileGenerator outputFileGenerator,
                          HandoffRequestRepository handoffRequestRepository,
                          OutputFileRepository outputFileRepository) {
        this.eligibilityChecker = eligibilityChecker;
        this.outputFileGenerator = outputFileGenerator;
        this.handoffRequestRepository = handoffRequestRepository;
        this.outputFileRepository = outputFileRepository;
    }

    public record HandoffOutcome(HandoffRequest request, OutputFile outputFile,
                                 boolean eligible, List<String> failedRules, List<String> reasons) {}

    @Transactional
    public HandoffOutcome requestHandoff(UUID paymentId) {
        EligibilityChecker.EligibilityCheckWithPayment check = eligibilityChecker.check(paymentId);
        EligibilityChecker.EligibilityCheckResult result = check.checkResult();

        HandoffRequest req = new HandoffRequest();
        req.setPaymentId(paymentId);
        req.setRequestedAt(Instant.now());

        if (!result.eligible()) {
            req.setEligibilityResult(EligibilityResult.INELIGIBLE);
            req.setEligibilityReason(String.join("; ", result.reasons()));
            req.setExecutionStatus(ExecutionStatus.SKIPPED);
            handoffRequestRepository.save(req);
            return new HandoffOutcome(req, null, false, result.failedRules(), result.reasons());
        }

        req.setEligibilityResult(EligibilityResult.ELIGIBLE);
        req.setExecutionStatus(ExecutionStatus.PENDING);
        handoffRequestRepository.save(req);

        try {
            OutputFile outputFile = outputFileGenerator.generate(paymentId, req.getId());
            req.setOutputFile(outputFile);
            req.setExecutionStatus(ExecutionStatus.SUCCESS);
            handoffRequestRepository.save(req);
            log.info("Handoff succeeded for payment {} → output file {}", paymentId, outputFile.getFilePath());
            return new HandoffOutcome(req, outputFile, true, List.of(), List.of());
        } catch (IOException e) {
            log.error("Failed to generate output file for payment {}: {}", paymentId, e.getMessage());
            req.setExecutionStatus(ExecutionStatus.FAILED);
            req.setEligibilityReason("OUTPUT_WRITE_FAILED: " + e.getMessage());
            handoffRequestRepository.save(req);
            throw new OutputWriteException("Unable to write output file: " + e.getMessage(), e, req);
        }
    }

    public Optional<HandoffRequest> findById(UUID handoffRequestId) {
        return handoffRequestRepository.findById(handoffRequestId);
    }

    public List<HandoffRequest> listFiltered(UUID paymentId, ExecutionStatus executionStatus) {
        return handoffRequestRepository.findFiltered(paymentId, executionStatus);
    }

    public List<OutputFile> listOutputFiles(UUID paymentId) {
        if (paymentId != null) {
            return outputFileRepository.findByPaymentId(paymentId);
        }
        return outputFileRepository.findAll();
    }

    public Optional<OutputFile> findOutputFileById(UUID outputFileId) {
        return outputFileRepository.findById(outputFileId);
    }

    public EligibilityChecker.EligibilityCheckResult checkEligibility(UUID paymentId) {
        return eligibilityChecker.check(paymentId).checkResult();
    }

    public static class OutputWriteException extends RuntimeException {
        private final HandoffRequest request;
        public OutputWriteException(String msg, Throwable cause, HandoffRequest request) {
            super(msg, cause);
            this.request = request;
        }
        public HandoffRequest getRequest() { return request; }
    }
}

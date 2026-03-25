package com.prototype.handoffservice.api;

import com.prototype.handoffservice.domain.*;
import com.prototype.handoffservice.service.EligibilityChecker;
import com.prototype.handoffservice.service.HandoffService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(HandoffController.class)
class HandoffControllerContractTest {

    @Autowired
    MockMvc mvc;

    @MockBean
    HandoffService handoffService;

    private HandoffRequest buildReq(UUID paymentId, EligibilityResult eligibilityResult,
                                     ExecutionStatus status) throws Exception {
        HandoffRequest r = new HandoffRequest();
        var idF = HandoffRequest.class.getDeclaredField("id");
        idF.setAccessible(true);
        idF.set(r, UUID.randomUUID());
        var createdF = HandoffRequest.class.getDeclaredField("createdAt");
        createdF.setAccessible(true);
        createdF.set(r, Instant.now());
        var updatedF = HandoffRequest.class.getDeclaredField("updatedAt");
        updatedF.setAccessible(true);
        updatedF.set(r, Instant.now());
        r.setPaymentId(paymentId);
        r.setRequestedAt(Instant.now());
        r.setEligibilityResult(eligibilityResult);
        r.setExecutionStatus(status);
        return r;
    }

    private OutputFile buildOutputFile(UUID paymentId) throws Exception {
        OutputFile f = new OutputFile();
        var idF = OutputFile.class.getDeclaredField("id");
        idF.setAccessible(true);
        idF.set(f, UUID.randomUUID());
        var createdF = OutputFile.class.getDeclaredField("createdAt");
        createdF.setAccessible(true);
        createdF.set(f, Instant.now());
        f.setPaymentId(paymentId);
        f.setFileName("test.json");
        f.setFilePath("/data/output/test.json");
        f.setGenerationResult(GenerationResult.SUCCESS);
        return f;
    }

    @Test
    void postHandoffReturns201OnSuccess() throws Exception {
        UUID paymentId = UUID.randomUUID();
        HandoffRequest req = buildReq(paymentId, EligibilityResult.ELIGIBLE, ExecutionStatus.SUCCESS);
        OutputFile outFile = buildOutputFile(paymentId);
        req.setOutputFile(outFile);
        HandoffService.HandoffOutcome outcome =
                new HandoffService.HandoffOutcome(req, outFile, true, List.of(), List.of());
        when(handoffService.requestHandoff(paymentId)).thenReturn(outcome);

        mvc.perform(post("/api/v1/handoffs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentId\":\"" + paymentId + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.eligibilityResult").value("ELIGIBLE"))
                .andExpect(jsonPath("$.executionStatus").value("SUCCESS"));
    }

    @Test
    void postHandoffReturns422WhenIneligible() throws Exception {
        UUID paymentId = UUID.randomUUID();
        HandoffRequest req = buildReq(paymentId, EligibilityResult.INELIGIBLE, ExecutionStatus.SKIPPED);
        HandoffService.HandoffOutcome outcome = new HandoffService.HandoffOutcome(
                req, null, false,
                List.of("E1", "E3"),
                List.of("Payment has not passed validation (status: INVALID)",
                        "Payment is not matched to a billing account (match status: UNMATCHED)"));
        when(handoffService.requestHandoff(paymentId)).thenReturn(outcome);

        mvc.perform(post("/api/v1/handoffs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentId\":\"" + paymentId + "\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.failedRules[0]").value("E1"));
    }

    @Test
    void postHandoffReturns404WhenPaymentNotFound() throws Exception {
        UUID paymentId = UUID.randomUUID();
        when(handoffService.requestHandoff(paymentId))
                .thenThrow(new EligibilityChecker.PaymentNotFoundException("Payment not found: " + paymentId));
        mvc.perform(post("/api/v1/handoffs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentId\":\"" + paymentId + "\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));
    }

    @Test
    void postHandoffReturns400WhenNoPaymentId() throws Exception {
        mvc.perform(post("/api/v1/handoffs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getHandoffReturns200WhenFound() throws Exception {
        UUID handoffId = UUID.randomUUID();
        HandoffRequest req = buildReq(UUID.randomUUID(), EligibilityResult.ELIGIBLE, ExecutionStatus.SUCCESS);
        when(handoffService.findById(handoffId)).thenReturn(Optional.of(req));
        mvc.perform(get("/api/v1/handoffs/{id}", handoffId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.executionStatus").value("SUCCESS"));
    }

    @Test
    void getHandoffReturns404WhenNotFound() throws Exception {
        UUID handoffId = UUID.randomUUID();
        when(handoffService.findById(handoffId)).thenReturn(Optional.empty());
        mvc.perform(get("/api/v1/handoffs/{id}", handoffId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));
    }

    @Test
    void eligibilityCheckReturns200() throws Exception {
        UUID paymentId = UUID.randomUUID();
        when(handoffService.checkEligibility(paymentId))
                .thenReturn(new EligibilityChecker.EligibilityCheckResult(true, List.of(), List.of()));
        mvc.perform(get("/api/v1/handoffs/eligibility/{paymentId}", paymentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eligible").value(true));
    }
}

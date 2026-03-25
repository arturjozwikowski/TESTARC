package com.prototype.matchingservice.api;

import com.prototype.matchingservice.domain.MatchStatus;
import com.prototype.matchingservice.domain.PaymentMatchResult;
import com.prototype.matchingservice.service.MatchingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(MatchingController.class)
class MatchingControllerContractTest {

    @Autowired
    MockMvc mvc;

    @MockBean
    MatchingService matchingService;

    @Test
    void runMatchingReturns200WithCounts() throws Exception {
        MatchingService.RunResult result =
                new MatchingService.RunResult(Instant.now(), 10, 7, 2, 1);
        when(matchingService.runMatching()).thenReturn(result);
        mvc.perform(post("/api/v1/matching/run"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPaymentsEvaluated").value(10))
                .andExpect(jsonPath("$.matched").value(7))
                .andExpect(jsonPath("$.unmatched").value(2))
                .andExpect(jsonPath("$.ambiguous").value(1));
    }

    @Test
    void getResultReturns200WhenFound() throws Exception {
        UUID paymentId = UUID.randomUUID();
        PaymentMatchResult r = new PaymentMatchResult();
        try {
            var idF = PaymentMatchResult.class.getDeclaredField("id");
            idF.setAccessible(true);
            idF.set(r, UUID.randomUUID());
            var createdF = PaymentMatchResult.class.getDeclaredField("createdAt");
            createdF.setAccessible(true);
            createdF.set(r, Instant.now());
            var updatedF = PaymentMatchResult.class.getDeclaredField("updatedAt");
            updatedF.setAccessible(true);
            updatedF.set(r, Instant.now());
        } catch (Exception ignored) {}
        r.setPaymentId(paymentId);
        r.setMatchStatus(MatchStatus.MATCHED);
        r.setMatchReason("Matched on IBAN: PL10105000997603123456789123");
        r.setMatchedAt(Instant.now());

        when(matchingService.getMatchResult(paymentId)).thenReturn(Optional.of(r));
        mvc.perform(get("/api/v1/matching/results/{id}", paymentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matchStatus").value("MATCHED"));
    }

    @Test
    void getResultReturns404WhenNotFound() throws Exception {
        UUID paymentId = UUID.randomUUID();
        when(matchingService.getMatchResult(paymentId)).thenReturn(Optional.empty());
        mvc.perform(get("/api/v1/matching/results/{id}", paymentId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));
    }
}

package com.prototype.handoffservice.service;

import com.prototype.handoffservice.domain.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class EligibilityCheckerUnitTest {

    private ImportedPaymentViewRepository paymentRepo;
    private PaymentMatchResultViewRepository matchRepo;
    private HandoffRequestRepository handoffRepo;
    private EligibilityChecker checker;

    @BeforeEach
    void setUp() {
        paymentRepo = mock(ImportedPaymentViewRepository.class);
        matchRepo = mock(PaymentMatchResultViewRepository.class);
        handoffRepo = mock(HandoffRequestRepository.class);
        checker = new EligibilityChecker(paymentRepo, matchRepo, handoffRepo);
    }

    private ImportedPaymentView paymentView(String validationStatus, String lifecycleStatus) throws Exception {
        ImportedPaymentView v = new ImportedPaymentView();
        var f1 = ImportedPaymentView.class.getDeclaredField("validationStatus");
        f1.setAccessible(true); f1.set(v, validationStatus);
        var f2 = ImportedPaymentView.class.getDeclaredField("lifecycleStatus");
        f2.setAccessible(true); f2.set(v, lifecycleStatus);
        return v;
    }

    private PaymentMatchResultView matchView(String status) throws Exception {
        PaymentMatchResultView m = new PaymentMatchResultView();
        var f = PaymentMatchResultView.class.getDeclaredField("matchStatus");
        f.setAccessible(true); f.set(m, status);
        return m;
    }

    @Test
    void eligibleWhenAllRulesPass() throws Exception {
        UUID paymentId = UUID.randomUUID();
        when(paymentRepo.findById(paymentId)).thenReturn(Optional.of(paymentView("VALID", "IMPORTED")));
        when(matchRepo.findByPaymentId(paymentId)).thenReturn(Optional.of(matchView("MATCHED")));
        when(handoffRepo.countSuccessfulByPaymentId(paymentId)).thenReturn(0L);

        var result = checker.check(paymentId);
        assertThat(result.checkResult().eligible()).isTrue();
        assertThat(result.checkResult().failedRules()).isEmpty();
    }

    @Test
    void failsE1WhenValidationStatusIsInvalid() throws Exception {
        UUID paymentId = UUID.randomUUID();
        when(paymentRepo.findById(paymentId)).thenReturn(Optional.of(paymentView("INVALID", "IMPORTED")));
        when(matchRepo.findByPaymentId(paymentId)).thenReturn(Optional.of(matchView("MATCHED")));
        when(handoffRepo.countSuccessfulByPaymentId(paymentId)).thenReturn(0L);

        var result = checker.check(paymentId);
        assertThat(result.checkResult().eligible()).isFalse();
        assertThat(result.checkResult().failedRules()).contains("E1");
    }

    @Test
    void failsE2WhenLifecycleIsHandedOff() throws Exception {
        UUID paymentId = UUID.randomUUID();
        when(paymentRepo.findById(paymentId)).thenReturn(Optional.of(paymentView("VALID", "HANDED_OFF")));
        when(matchRepo.findByPaymentId(paymentId)).thenReturn(Optional.of(matchView("MATCHED")));
        when(handoffRepo.countSuccessfulByPaymentId(paymentId)).thenReturn(0L);

        var result = checker.check(paymentId);
        assertThat(result.checkResult().failedRules()).contains("E2");
    }

    @Test
    void failsE3WhenMatchStatusIsUnmatched() throws Exception {
        UUID paymentId = UUID.randomUUID();
        when(paymentRepo.findById(paymentId)).thenReturn(Optional.of(paymentView("VALID", "IMPORTED")));
        when(matchRepo.findByPaymentId(paymentId)).thenReturn(Optional.of(matchView("UNMATCHED")));
        when(handoffRepo.countSuccessfulByPaymentId(paymentId)).thenReturn(0L);

        var result = checker.check(paymentId);
        assertThat(result.checkResult().failedRules()).contains("E3");
    }

    @Test
    void failsE3WhenNoMatchResultExists() throws Exception {
        UUID paymentId = UUID.randomUUID();
        when(paymentRepo.findById(paymentId)).thenReturn(Optional.of(paymentView("VALID", "IMPORTED")));
        when(matchRepo.findByPaymentId(paymentId)).thenReturn(Optional.empty());
        when(handoffRepo.countSuccessfulByPaymentId(paymentId)).thenReturn(0L);

        var result = checker.check(paymentId);
        assertThat(result.checkResult().failedRules()).contains("E3");
        assertThat(result.checkResult().reasons().get(0)).contains("NONE");
    }

    @Test
    void failsE4WhenSuccessfulHandoffAlreadyExists() throws Exception {
        UUID paymentId = UUID.randomUUID();
        when(paymentRepo.findById(paymentId)).thenReturn(Optional.of(paymentView("VALID", "IMPORTED")));
        when(matchRepo.findByPaymentId(paymentId)).thenReturn(Optional.of(matchView("MATCHED")));
        when(handoffRepo.countSuccessfulByPaymentId(paymentId)).thenReturn(1L);

        var result = checker.check(paymentId);
        assertThat(result.checkResult().failedRules()).contains("E4");
    }

    @Test
    void multipleRulesCanFailSimultaneously() throws Exception {
        UUID paymentId = UUID.randomUUID();
        when(paymentRepo.findById(paymentId)).thenReturn(Optional.of(paymentView("INVALID", "HANDED_OFF")));
        when(matchRepo.findByPaymentId(paymentId)).thenReturn(Optional.of(matchView("UNMATCHED")));
        when(handoffRepo.countSuccessfulByPaymentId(paymentId)).thenReturn(2L);

        var result = checker.check(paymentId);
        assertThat(result.checkResult().eligible()).isFalse();
        assertThat(result.checkResult().failedRules()).containsExactlyInAnyOrder("E1", "E2", "E3", "E4");
    }

    @Test
    void throwsWhenPaymentNotFound() {
        UUID paymentId = UUID.randomUUID();
        when(paymentRepo.findById(paymentId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> checker.check(paymentId))
                .isInstanceOf(EligibilityChecker.PaymentNotFoundException.class);
    }
}

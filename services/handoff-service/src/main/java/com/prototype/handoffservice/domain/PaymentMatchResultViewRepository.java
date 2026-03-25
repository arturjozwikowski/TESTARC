package com.prototype.handoffservice.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PaymentMatchResultViewRepository extends JpaRepository<PaymentMatchResultView, UUID> {
    Optional<PaymentMatchResultView> findByPaymentId(UUID paymentId);
}

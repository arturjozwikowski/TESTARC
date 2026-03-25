package com.prototype.handoffservice.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PaymentMatchResultFullRepository extends JpaRepository<PaymentMatchResultFull, UUID> {
    Optional<PaymentMatchResultFull> findByPaymentId(UUID paymentId);
}

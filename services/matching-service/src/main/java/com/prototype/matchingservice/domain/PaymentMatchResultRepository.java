package com.prototype.matchingservice.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentMatchResultRepository extends JpaRepository<PaymentMatchResult, UUID> {

    Optional<PaymentMatchResult> findByPaymentId(UUID paymentId);

    List<PaymentMatchResult> findByBillingAccountId(UUID billingAccountId);

    @Query("SELECT COUNT(r) FROM PaymentMatchResult r WHERE r.billingAccount.id = :accountId AND r.matchStatus = 'MATCHED'")
    long countMatchedByBillingAccountId(@Param("accountId") UUID accountId);
}

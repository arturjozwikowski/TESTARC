package com.prototype.handoffservice.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface HandoffRequestRepository extends JpaRepository<HandoffRequest, UUID> {

    List<HandoffRequest> findByPaymentId(UUID paymentId);

    List<HandoffRequest> findByExecutionStatus(ExecutionStatus executionStatus);

    @Query("""
        SELECT COUNT(r) FROM HandoffRequest r
        WHERE r.paymentId = :paymentId AND r.executionStatus = 'SUCCESS'
        """)
    long countSuccessfulByPaymentId(@Param("paymentId") UUID paymentId);

    @Query("""
        SELECT r FROM HandoffRequest r
        WHERE (:paymentId IS NULL OR r.paymentId = :paymentId)
          AND (:executionStatus IS NULL OR r.executionStatus = :executionStatus)
        ORDER BY r.requestedAt DESC
        """)
    List<HandoffRequest> findFiltered(@Param("paymentId") UUID paymentId,
                                      @Param("executionStatus") ExecutionStatus executionStatus);
}

package com.prototype.handoffservice.domain;

import jakarta.persistence.*;

import java.util.UUID;

/**
 * Read-only projection of payment_match_results (owned by matching-service, same DB).
 */
@Entity
@Table(name = "payment_match_results")
public class PaymentMatchResultView {

    @Id
    private UUID id;

    @Column(name = "payment_id", nullable = false)
    private UUID paymentId;

    @Column(name = "match_status", length = 20)
    private String matchStatus;

    public PaymentMatchResultView() {}

    public UUID getId() { return id; }
    public UUID getPaymentId() { return paymentId; }
    public String getMatchStatus() { return matchStatus; }
}

package com.prototype.handoffservice.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/**
 * Full read-only projection of payment_match_results including billing account join.
 */
@Entity
@Table(name = "payment_match_results")
public class PaymentMatchResultFull {

    @Id
    private UUID id;

    @Column(name = "payment_id", nullable = false)
    private UUID paymentId;

    @Column(name = "billing_account_id")
    private UUID billingAccountId;

    @Column(name = "match_status", length = 20)
    private String matchStatus;

    public PaymentMatchResultFull() {}

    public UUID getId() { return id; }
    public UUID getPaymentId() { return paymentId; }
    public UUID getBillingAccountId() { return billingAccountId; }
    public String getMatchStatus() { return matchStatus; }
}

package com.prototype.matchingservice.domain;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Read-only projection of imported_payments from import-service (same DB, different schema prefix).
 * This entity is never inserted or updated by matching-service.
 */
@Entity
@Table(name = "imported_payments")
public class ImportedPaymentReadOnly {

    @Id
    private UUID id;

    @Column(name = "source_profile", length = 30)
    private String sourceProfile;

    @Column(name = "payer_account_id", length = 100)
    private String payerAccountId;

    @Column(name = "payer_iban", length = 100)
    private String payerIban;

    @Column(name = "payer_tax_id", length = 50)
    private String payerTaxId;

    @Column(name = "lifecycle_status", length = 30)
    private String lifecycleStatus;

    @Column(name = "validation_status", length = 20)
    private String validationStatus;

    public ImportedPaymentReadOnly() {}

    public UUID getId() { return id; }
    public String getSourceProfile() { return sourceProfile; }
    public String getPayerAccountId() { return payerAccountId; }
    public String getPayerIban() { return payerIban; }
    public String getPayerTaxId() { return payerTaxId; }
    public String getLifecycleStatus() { return lifecycleStatus; }
    public String getValidationStatus() { return validationStatus; }
}

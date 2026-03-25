package com.prototype.handoffservice.domain;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Full read-only projection of imported_payments for output file generation.
 */
@Entity
@Table(name = "imported_payments")
public class ImportedPaymentFull {

    @Id
    private UUID id;

    @Column(name = "input_file_id")
    private UUID inputFileId;

    @Column(name = "source_profile", length = 30)
    private String sourceProfile;

    @Column(name = "source_payment_id", length = 100)
    private String sourcePaymentId;

    @Column(name = "payer_account_id", length = 100)
    private String payerAccountId;

    @Column(name = "payer_iban", length = 100)
    private String payerIban;

    @Column(name = "payer_tax_id", length = 50)
    private String payerTaxId;

    @Column(name = "payer_name", length = 200)
    private String payerName;

    @Column(name = "amount", precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(name = "currency", length = 10)
    private String currency;

    @Column(name = "payment_date")
    private LocalDate paymentDate;

    @Column(name = "validation_status", length = 20)
    private String validationStatus;

    @Column(name = "lifecycle_status", length = 30)
    private String lifecycleStatus;

    public ImportedPaymentFull() {}

    public UUID getId() { return id; }
    public UUID getInputFileId() { return inputFileId; }
    public String getSourceProfile() { return sourceProfile; }
    public String getSourcePaymentId() { return sourcePaymentId; }
    public String getPayerAccountId() { return payerAccountId; }
    public String getPayerIban() { return payerIban; }
    public String getPayerTaxId() { return payerTaxId; }
    public String getPayerName() { return payerName; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public LocalDate getPaymentDate() { return paymentDate; }
    public String getValidationStatus() { return validationStatus; }
    public String getLifecycleStatus() { return lifecycleStatus; }
}

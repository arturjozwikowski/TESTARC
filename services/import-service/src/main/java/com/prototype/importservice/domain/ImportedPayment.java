package com.prototype.importservice.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "imported_payments")
public class ImportedPayment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "input_file_id", nullable = false)
    private InputFile inputFile;

    @Column(name = "source_profile", nullable = false, length = 20)
    private String sourceProfile;

    @Column(name = "source_payment_id", length = 255)
    private String sourcePaymentId;

    @Column(name = "payer_account_id", length = 255)
    private String payerAccountId;

    @Column(name = "payer_iban", length = 34)
    private String payerIban;

    @Column(name = "payer_tax_id", length = 32)
    private String payerTaxId;

    @Column(name = "payer_name", length = 500)
    private String payerName;

    @Column(name = "amount", precision = 18, scale = 4)
    private BigDecimal amount;

    @Column(name = "currency", length = 3)
    private String currency;

    @Column(name = "payment_date")
    private LocalDate paymentDate;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "raw_data", columnDefinition = "jsonb")
    private Map<String, Object> rawData;

    @Column(name = "validation_status", nullable = false, length = 20)
    private String validationStatus = "PENDING";

    @Column(name = "validation_message", columnDefinition = "TEXT")
    private String validationMessage;

    @Column(name = "lifecycle_status", nullable = false, length = 30)
    private String lifecycleStatus = "IMPORTED";

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt = OffsetDateTime.now();

    public UUID getId() { return id; }
    public InputFile getInputFile() { return inputFile; }
    public void setInputFile(InputFile inputFile) { this.inputFile = inputFile; }
    public String getSourceProfile() { return sourceProfile; }
    public void setSourceProfile(String sourceProfile) { this.sourceProfile = sourceProfile; }
    public String getSourcePaymentId() { return sourcePaymentId; }
    public void setSourcePaymentId(String sourcePaymentId) { this.sourcePaymentId = sourcePaymentId; }
    public String getPayerAccountId() { return payerAccountId; }
    public void setPayerAccountId(String payerAccountId) { this.payerAccountId = payerAccountId; }
    public String getPayerIban() { return payerIban; }
    public void setPayerIban(String payerIban) { this.payerIban = payerIban; }
    public String getPayerTaxId() { return payerTaxId; }
    public void setPayerTaxId(String payerTaxId) { this.payerTaxId = payerTaxId; }
    public String getPayerName() { return payerName; }
    public void setPayerName(String payerName) { this.payerName = payerName; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public LocalDate getPaymentDate() { return paymentDate; }
    public void setPaymentDate(LocalDate paymentDate) { this.paymentDate = paymentDate; }
    public Map<String, Object> getRawData() { return rawData; }
    public void setRawData(Map<String, Object> rawData) { this.rawData = rawData; }
    public String getValidationStatus() { return validationStatus; }
    public void setValidationStatus(String validationStatus) { this.validationStatus = validationStatus; }
    public String getValidationMessage() { return validationMessage; }
    public void setValidationMessage(String validationMessage) { this.validationMessage = validationMessage; }
    public String getLifecycleStatus() { return lifecycleStatus; }
    public void setLifecycleStatus(String lifecycleStatus) { this.lifecycleStatus = lifecycleStatus; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}

package com.prototype.handoffservice.domain;

import jakarta.persistence.*;

import java.util.UUID;

/**
 * Read-only projection of imported_payments (owned by import-service, same DB).
 */
@Entity
@Table(name = "imported_payments")
public class ImportedPaymentView {

    @Id
    private UUID id;

    @Column(name = "validation_status", length = 20)
    private String validationStatus;

    @Column(name = "lifecycle_status", length = 30)
    private String lifecycleStatus;

    public ImportedPaymentView() {}

    public UUID getId() { return id; }
    public String getValidationStatus() { return validationStatus; }
    public String getLifecycleStatus() { return lifecycleStatus; }
}

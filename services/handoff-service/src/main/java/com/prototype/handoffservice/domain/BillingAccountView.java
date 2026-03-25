package com.prototype.handoffservice.domain;

import jakarta.persistence.*;

import java.util.UUID;

/**
 * Read-only projection of billing_accounts for output file generation.
 */
@Entity
@Table(name = "billing_accounts")
public class BillingAccountView {

    @Id
    private UUID id;

    @Column(name = "account_identifier", length = 100)
    private String accountIdentifier;

    @Column(name = "iban", length = 50)
    private String iban;

    @Column(name = "tax_identifier", length = 50)
    private String taxIdentifier;

    @Column(name = "customer_name", length = 200)
    private String customerName;

    public BillingAccountView() {}

    public UUID getId() { return id; }
    public String getAccountIdentifier() { return accountIdentifier; }
    public String getIban() { return iban; }
    public String getTaxIdentifier() { return taxIdentifier; }
    public String getCustomerName() { return customerName; }
}

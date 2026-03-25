-- V2: matching-service owns: billing_accounts, payment_match_results

CREATE TABLE billing_accounts (
    id                  UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    account_identifier  VARCHAR(255) NOT NULL UNIQUE,
    iban                VARCHAR(34)  NOT NULL UNIQUE,
    tax_identifier      VARCHAR(32)  NOT NULL UNIQUE,
    customer_name       VARCHAR(500),
    status              VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_billing_accounts_iban   ON billing_accounts(iban);
CREATE INDEX idx_billing_accounts_tax_id ON billing_accounts(tax_identifier);
CREATE INDEX idx_billing_accounts_status ON billing_accounts(status);

CREATE TABLE payment_match_results (
    id                  UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    payment_id          UUID         NOT NULL REFERENCES imported_payments(id),
    billing_account_id  UUID         REFERENCES billing_accounts(id),
    match_status        VARCHAR(20)  NOT NULL,
    match_reason        TEXT,
    matched_at          TIMESTAMPTZ,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_payment_match UNIQUE (payment_id)
);

CREATE INDEX idx_pmr_payment      ON payment_match_results(payment_id);
CREATE INDEX idx_pmr_account      ON payment_match_results(billing_account_id);
CREATE INDEX idx_pmr_match_status ON payment_match_results(match_status);

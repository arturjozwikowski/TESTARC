-- V1: import-service owns: input_files, imported_payments, application_logs

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

CREATE TABLE input_files (
    id               UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    file_name        VARCHAR(255) NOT NULL,
    directory_path   VARCHAR(1024) NOT NULL,
    format_type      VARCHAR(20)  NOT NULL,
    import_status    VARCHAR(30)  NOT NULL DEFAULT 'PENDING',
    imported_at      TIMESTAMPTZ,
    error_message    TEXT,
    record_count     INTEGER,
    valid_count      INTEGER,
    invalid_count    INTEGER,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_input_files_path UNIQUE (file_name, directory_path)
);

CREATE INDEX idx_input_files_status  ON input_files(import_status);
CREATE INDEX idx_input_files_created ON input_files(created_at DESC);

CREATE TABLE imported_payments (
    id                  UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    input_file_id       UUID         NOT NULL REFERENCES input_files(id),
    source_profile      VARCHAR(20)  NOT NULL,
    source_payment_id   VARCHAR(255),
    payer_account_id    VARCHAR(255),
    payer_iban          VARCHAR(34),
    payer_tax_id        VARCHAR(32),
    payer_name          VARCHAR(500),
    amount              NUMERIC(18, 4),
    currency            CHAR(3),
    payment_date        DATE,
    raw_data            JSONB,
    validation_status   VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    validation_message  TEXT,
    lifecycle_status    VARCHAR(30)  NOT NULL DEFAULT 'IMPORTED',
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_imported_payments_file    ON imported_payments(input_file_id);
CREATE INDEX idx_imported_payments_profile ON imported_payments(source_profile);
CREATE INDEX idx_imported_payments_src_id  ON imported_payments(source_payment_id);
CREATE INDEX idx_imported_payments_acc_id  ON imported_payments(payer_account_id);
CREATE INDEX idx_imported_payments_iban    ON imported_payments(payer_iban);
CREATE INDEX idx_imported_payments_tax_id  ON imported_payments(payer_tax_id);
CREATE INDEX idx_imported_payments_vstatus ON imported_payments(validation_status);
CREATE INDEX idx_imported_payments_lstatus ON imported_payments(lifecycle_status);

CREATE TABLE application_logs (
    id              UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    event_type      VARCHAR(100) NOT NULL,
    event_timestamp TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    service_name    VARCHAR(50)  NOT NULL,
    entity_type     VARCHAR(50),
    entity_id       UUID,
    outcome         VARCHAR(20)  NOT NULL,
    details         JSONB,
    trace_id        VARCHAR(64),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_app_logs_event_ts ON application_logs(event_timestamp DESC);
CREATE INDEX idx_app_logs_svc      ON application_logs(service_name);
CREATE INDEX idx_app_logs_entity   ON application_logs(entity_type, entity_id);
CREATE INDEX idx_app_logs_outcome  ON application_logs(outcome);

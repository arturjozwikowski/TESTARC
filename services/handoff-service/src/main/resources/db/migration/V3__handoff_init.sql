-- V3: handoff-service owns: handoff_requests, output_files

CREATE TABLE output_files (
    id                  UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    payment_id          UUID         NOT NULL REFERENCES imported_payments(id),
    file_name           VARCHAR(255) NOT NULL,
    file_path           VARCHAR(1024) NOT NULL UNIQUE,
    generation_result   VARCHAR(20)  NOT NULL,
    generation_message  TEXT,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_output_files_payment ON output_files(payment_id);
CREATE INDEX idx_output_files_created ON output_files(created_at DESC);

CREATE TABLE handoff_requests (
    id                  UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    payment_id          UUID         NOT NULL REFERENCES imported_payments(id),
    requested_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    eligibility_result  VARCHAR(20)  NOT NULL,
    eligibility_reason  TEXT,
    execution_status    VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    output_file_id      UUID         REFERENCES output_files(id),
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_handoff_payment ON handoff_requests(payment_id);
CREATE INDEX idx_handoff_status  ON handoff_requests(execution_status);
CREATE INDEX idx_handoff_req_at  ON handoff_requests(requested_at DESC);

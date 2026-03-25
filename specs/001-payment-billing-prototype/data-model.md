# Data Model: Payment Import and Billing Handoff Prototype

**Feature**: 001-payment-billing-prototype  
**Phase**: 1 — Design  
**Date**: 2026-03-25  
**Schema**: `public` in PostgreSQL database `payment_billing_db` (shared schema, prototype)

---

## Entity Relationship Overview

```
input_files (1) ──────────── (N) imported_payments
                                        │
          ┌─────────────────────────────┤
          │                             │
  billing_accounts (1) ── (N) payment_match_results (N) ── (1) imported_payments
                                        
  imported_payments (1) ──────────── (N) handoff_requests
                                              │
                                    output_files (1) ──── (1) handoff_requests

  application_logs (standalone — written by all services)
```

---

## Tables

### `input_files`

Stores metadata for each source file discovered and processed by the import-service.

**Owned by**: import-service  
**Migration**: `V1__import_init.sql`

```sql
CREATE TABLE input_files (
    id                  UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    file_name           VARCHAR(255)    NOT NULL,
    directory_path      VARCHAR(1024)   NOT NULL,
    format_type         VARCHAR(20)     NOT NULL,      -- BANKPL | PAYPAL | CUSTCAN | PROFILE_UNKNOWN
    import_status       VARCHAR(30)     NOT NULL DEFAULT 'PENDING',
                                                        -- PENDING | IN_PROGRESS | COMPLETED
                                                        -- COMPLETED_PARTIAL | COMPLETED_EMPTY
                                                        -- FAILED
    imported_at         TIMESTAMPTZ,
    error_message       TEXT,
    record_count        INTEGER,
    valid_count         INTEGER,
    invalid_count       INTEGER,
    created_at          TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_input_files_path UNIQUE (file_name, directory_path)
);

CREATE INDEX idx_input_files_status ON input_files(import_status);
CREATE INDEX idx_input_files_created ON input_files(created_at DESC);
```

**Field notes**:
- `format_type`: set by import-service at discovery time based on directory path profile mapping.
- `import_status`: transitions: `PENDING → IN_PROGRESS → COMPLETED | COMPLETED_PARTIAL | COMPLETED_EMPTY | FAILED`.
- `record_count / valid_count / invalid_count`: populated after import completes.

---

### `imported_payments`

One row per payment record extracted from an input file.

**Owned by**: import-service  
**Migration**: `V1__import_init.sql`

```sql
CREATE TABLE imported_payments (
    id                      UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    input_file_id           UUID            NOT NULL REFERENCES input_files(id),
    source_profile          VARCHAR(20)     NOT NULL,    -- BANKPL | PAYPAL | CUSTCAN
    source_payment_id       VARCHAR(255),                -- profile-native id column
    payer_account_id        VARCHAR(255),                -- BANKPL: payer_id
    payer_iban              VARCHAR(34),                 -- PAYPAL: iban
    payer_tax_id            VARCHAR(32),                 -- CUSTCAN: taxId / NIP
    payer_name              VARCHAR(500),
    amount                  NUMERIC(18, 4),
    currency                CHAR(3),                     -- ISO 4217; nullable for profiles without source currency
    payment_date            DATE,
    raw_data                JSONB,                       -- original parsed record (for audit)
    validation_status       VARCHAR(20)     NOT NULL DEFAULT 'PENDING',
                                                         -- PENDING | VALID | INVALID
    validation_message      TEXT,
    lifecycle_status        VARCHAR(30)     NOT NULL DEFAULT 'IMPORTED',
                                                         -- IMPORTED | MATCHED | UNMATCHED
                                                         -- AMBIGUOUS | HANDED_OFF
    created_at              TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_imported_payments_file    ON imported_payments(input_file_id);
CREATE INDEX idx_imported_payments_profile ON imported_payments(source_profile);
CREATE INDEX idx_imported_payments_src_id  ON imported_payments(source_payment_id);
CREATE INDEX idx_imported_payments_acc_id  ON imported_payments(payer_account_id);
CREATE INDEX idx_imported_payments_iban    ON imported_payments(payer_iban);
CREATE INDEX idx_imported_payments_tax_id  ON imported_payments(payer_tax_id);
CREATE INDEX idx_imported_payments_vstatus ON imported_payments(validation_status);
CREATE INDEX idx_imported_payments_lstatus ON imported_payments(lifecycle_status);
```

**Field notes**:
- `source_profile`: records which CSV profile was used during conversion.
- `source_payment_id`: stores the source-system payment id from the CSV row.
- `payer_account_id`, `payer_iban`, `payer_tax_id`: only one is normally populated for a given profile; the others remain NULL.
- `raw_data`: JSON snapshot of the original parsed record before conversion; retained for audit (FR-015).
- `lifecycle_status`: updated by matching-service (MATCHED/UNMATCHED/AMBIGUOUS) and handoff-service (HANDED_OFF).
- `updated_at`: must be kept current via application logic on each update.

---

### `billing_accounts`

Business accounts maintained within the application, used as the matching target for payments.

**Owned by**: matching-service  
**Migration**: `V2__matching_init.sql`

```sql
CREATE TABLE billing_accounts (
    id                      UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    account_identifier      VARCHAR(255)    NOT NULL UNIQUE,   -- internal unique ID
    iban                    VARCHAR(34)     NOT NULL UNIQUE,
    tax_identifier          VARCHAR(32)     NOT NULL UNIQUE,   -- NIP / tax number
    customer_name           VARCHAR(500),
    status                  VARCHAR(20)     NOT NULL DEFAULT 'ACTIVE',  -- ACTIVE | INACTIVE
    created_at              TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_billing_accounts_iban   ON billing_accounts(iban);
CREATE INDEX idx_billing_accounts_tax_id ON billing_accounts(tax_identifier);
CREATE INDEX idx_billing_accounts_status ON billing_accounts(status);
```

**Field notes**:
- `account_identifier`: matched against `imported_payments.payer_account_id` for BANKPL records.
- `iban`: matched against `imported_payments.payer_iban` for PAYPAL records after normalization.
- `tax_identifier`: matched against `imported_payments.payer_tax_id` for CUSTCAN records after normalization.
- Only `ACTIVE` accounts participate in matching.

---

### `payment_match_results`

One row per payment, storing the current match outcome. Overwritten (upsert) on each matching run.

**Owned by**: matching-service  
**Migration**: `V2__matching_init.sql`

```sql
CREATE TABLE payment_match_results (
    id                  UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    payment_id          UUID            NOT NULL REFERENCES imported_payments(id),
    billing_account_id  UUID            REFERENCES billing_accounts(id),   -- NULL if UNMATCHED/AMBIGUOUS
    match_status        VARCHAR(20)     NOT NULL,   -- MATCHED | UNMATCHED | AMBIGUOUS
    match_reason        TEXT,
    matched_at          TIMESTAMPTZ,
    created_at          TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_payment_match UNIQUE (payment_id)   -- one result per payment
);

CREATE INDEX idx_pmr_payment        ON payment_match_results(payment_id);
CREATE INDEX idx_pmr_account        ON payment_match_results(billing_account_id);
CREATE INDEX idx_pmr_match_status   ON payment_match_results(match_status);
```

**Field notes**:
- `UNIQUE (payment_id)`: enforces one current match result per payment; upsert on re-run updates this row.
- `billing_account_id` is NULL when `match_status` is `UNMATCHED` or `AMBIGUOUS`.
- `matched_at`: set only when `match_status = 'MATCHED'`.

---

### `handoff_requests`

Records every operator-initiated handoff attempt, including ineligible attempts.

**Owned by**: handoff-service  
**Migration**: `V3__handoff_init.sql`

```sql
CREATE TABLE handoff_requests (
    id                  UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    payment_id          UUID            NOT NULL REFERENCES imported_payments(id),
    requested_at        TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    eligibility_result  VARCHAR(20)     NOT NULL,   -- ELIGIBLE | INELIGIBLE
    eligibility_reason  TEXT,                        -- populated when INELIGIBLE or on error
    execution_status    VARCHAR(20)     NOT NULL DEFAULT 'PENDING',
                                                     -- PENDING | SUCCESS | FAILED | SKIPPED
    output_file_id      UUID            REFERENCES output_files(id),  -- populated on SUCCESS
    created_at          TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_handoff_payment  ON handoff_requests(payment_id);
CREATE INDEX idx_handoff_status   ON handoff_requests(execution_status);
CREATE INDEX idx_handoff_req_at   ON handoff_requests(requested_at DESC);
```

**Field notes**:
- All attempts are recorded — including ineligible ones — to provide full audit history (FR-010, FR-014).
- Repeated handoff attempts are persisted as separate audit records.
- `execution_status = 'SKIPPED'` for ineligible requests where no file generation was attempted.
- `output_file_id` is populated only when `execution_status = 'SUCCESS'`.

---

### `output_files`

Metadata for each local file generated during a successful handoff.

**Owned by**: handoff-service  
**Migration**: `V3__handoff_init.sql`

```sql
CREATE TABLE output_files (
    id                  UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    payment_id          UUID            NOT NULL REFERENCES imported_payments(id),
    file_name           VARCHAR(255)    NOT NULL,
    file_path           VARCHAR(1024)   NOT NULL UNIQUE,
    generation_result   VARCHAR(20)     NOT NULL,   -- SUCCESS | FAILED
    generation_message  TEXT,
    created_at          TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_output_files_payment ON output_files(payment_id);
CREATE INDEX idx_output_files_created ON output_files(created_at DESC);
```

**Field notes**:
- At most one successful output file should exist per payment from a business perspective, even though the technical relationship remains flexible for audit-safe persistence.
- `file_path` has a unique constraint — no two output records can point to the same physical file.
- `generation_message` stores I/O error details when `generation_result = 'FAILED'`.
- File name pattern: `{payment_id}_{yyyyMMddHHmmss}.json` (see research.md §4).

---

### `application_logs`

Time-ordered event log written by all three services for observability (FR-014).

**Owned by**: import-service (migration), written by all services  
**Migration**: `V1__import_init.sql`

```sql
CREATE TABLE application_logs (
    id              UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    event_type      VARCHAR(100)    NOT NULL,    -- e.g., FILE_DISCOVERED, FILE_IMPORTED,
                                                  -- PAYMENT_VALIDATED, MATCH_EXECUTED,
                                                  -- HANDOFF_REQUESTED, HANDOFF_SUCCESS,
                                                  -- HANDOFF_FAILED
    event_timestamp TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    service_name    VARCHAR(50)     NOT NULL,    -- import-service | matching-service | handoff-service
    entity_type     VARCHAR(50),                 -- InputFile | ImportedPayment | BillingAccount
                                                  -- PaymentMatchResult | HandoffRequest | OutputFile
    entity_id       UUID,
    outcome         VARCHAR(20)     NOT NULL,    -- SUCCESS | FAILURE | PARTIAL | SKIPPED
    details         JSONB,                        -- arbitrary structured context
    trace_id        VARCHAR(64),                  -- request trace identifier
    created_at      TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_app_logs_event_ts  ON application_logs(event_timestamp DESC);
CREATE INDEX idx_app_logs_svc       ON application_logs(service_name);
CREATE INDEX idx_app_logs_entity    ON application_logs(entity_type, entity_id);
CREATE INDEX idx_app_logs_outcome   ON application_logs(outcome);
```

**Standard event types**:

| Event Type | Service | Outcome values |
|------------|---------|----------------|
| `FILE_DISCOVERED` | import-service | SUCCESS, FAILURE |
| `FILE_IMPORTED` | import-service | SUCCESS, PARTIAL, FAILURE |
| `PAYMENT_VALIDATED` | import-service | SUCCESS, FAILURE |
| `MATCH_EXECUTED` | matching-service | SUCCESS, PARTIAL |
| `BILLING_ACCOUNT_CREATED` | matching-service | SUCCESS |
| `BILLING_ACCOUNT_UPDATED` | matching-service | SUCCESS |
| `BILLING_ACCOUNT_DELETED` | matching-service | SUCCESS |
| `HANDOFF_REQUESTED` | handoff-service | SUCCESS, SKIPPED |
| `HANDOFF_FILE_GENERATED` | handoff-service | SUCCESS, FAILURE |

---

## Flyway Migration File Naming Convention

```
services/
├── import-service/src/main/resources/db/migration/
│   └── V1__import_init.sql          # Creates: input_files, imported_payments, application_logs
│
├── matching-service/src/main/resources/db/migration/
│   └── V2__matching_init.sql        # Creates: billing_accounts, payment_match_results
│
└── handoff-service/src/main/resources/db/migration/
    └── V3__handoff_init.sql         # Creates: handoff_requests, output_files
```

**Rules**:
- Version numbers are globally sequential across all services to avoid Flyway checksum conflicts on the shared schema history.
- Each service applies Flyway on startup; since all three may start simultaneously in Docker Compose, numeric ordering ensures correct dependency resolution (V1 before V2 before V3).
- Additive changes only (new columns nullable, new tables); destructive DDL (DROP, ALTER...NOT NULL) requires a new higher-version migration.

---

## ERD (Text Description)

```
input_files
  └─< imported_payments (FK: input_file_id)
        └─< payment_match_results (FK: payment_id) >─ billing_accounts (FK: billing_account_id)
        └─< handoff_requests (FK: payment_id)
              └─ output_files (FK: output_file_id in handoff_requests; FK: payment_id in output_files)

application_logs (standalone; entity_id references any entity UUID)
```

**Cardinalities**:
- `input_files` → `imported_payments`: 1:N (one file, many payment records)
- `imported_payments` → `payment_match_results`: 1:1 (unique constraint on `payment_id`)
- `billing_accounts` → `payment_match_results`: 1:N (one account can match many payments)
- `imported_payments` → `handoff_requests`: 1:N (history of attempts; eligibility rule E4 prevents multiple successes)
- `handoff_requests` → `output_files`: 1:1 (one output file per successful handoff request)
- `imported_payments` → `output_files`: 1:N (technical FK; in practice 1:1 due to eligibility rule E4)

---

## Notes on Cross-Service Data Access

In the shared-schema prototype, services may read tables they do not own:
- matching-service reads `imported_payments` (read-only) to fetch payment data for matching.
- handoff-service reads `imported_payments` and `payment_match_results` (read-only) to evaluate eligibility.
- All services write to `application_logs`.

No service may write to a table it does not own. Cross-service access within the shared schema is restricted to documented read-only queries outside the owning service. When migrating to per-service schemas, these cross-service reads become REST API calls.

# Research: Payment Import and Billing Handoff Prototype

**Feature**: 001-payment-billing-prototype  
**Phase**: 0 — Outline & Research  
**Date**: 2026-03-25

---

## 1. Input Format Profiles

### Decision

Three supported CSV input profiles, mapped to local folder paths:

| Profile ID | Transport | Folder Path | File Extension | Required Columns |
|------------|-----------|-------------|----------------|------------------|
| `BANKPL` | CSV (UTF-8, header row required) | `.../data/input/bankpl/` | `.csv` | `id`, `payer_id`, `payer_name`, `amount`, `date`, `currency` |
| `PAYPAL` | CSV (UTF-8, header row required) | `.../data/input/paypal/` | `.csv` | `id`, `date`, `iban`, `payer_name`, `amount` |
| `CUSTCAN` | CSV (UTF-8, header row required) | `.../data/input/custcan/` | `.csv` | `id`, `date`, `taxId`, `amount` |

**BANKPL CSV layout**:
```
id,payer_id,payer_name,amount,date,currency
```

**PAYPAL CSV layout**:
```
id,date,iban,payer_name,amount
```

**CUSTCAN CSV layout**:
```
id,date,taxId,amount
```

### Rationale

- All three source variants are CSV, which keeps the import stack simple and aligned with the user requirement.
- Folder-based profile selection satisfies FR-004 without inspecting file content before routing.
- Different source systems can keep their native column sets while the import-service converts them into a normalized database model.
- Amounts are parsed from CSV strings into decimal values before persistence.
- `currency` is provided only by BANKPL; PAYPAL and CUSTCAN records keep `currency` null unless a later business rule introduces a default.

### Alternatives Considered

- Separate transports (CSV, XML, JSON): rejected — all source files are CSV and vary only by column set.
- Excel/XLSX: rejected — requires Apache POI, adds dependency weight with no defined use case.
- Auto-detection via content inspection: rejected — FR-004 explicitly mandates folder-based detection.

---

## 2. Format Detection Approach (Folder Path → Profile Mapping)

### Decision

`FormatProfileConfig` is a Spring `@ConfigurationProperties` bean loaded from `application.yml` in the import-service. It maps configured base paths to `InputProfileType` enum values (`BANKPL`, `PAYPAL`, `CUSTCAN`).

```yaml
# import-service/src/main/resources/application.yml
import:
  format-profiles:
    bankpl:
      base-path: /data/input/bankpl
    paypal:
      base-path: /data/input/paypal
    custcan:
      base-path: /data/input/custcan
  output:
    base-path: /data/output
```

Detection logic in `FileDiscoveryService`:
1. Resolve the absolute path of the candidate file.
2. Iterate configured format profiles; return the first whose `base-path` is a prefix of the file path.
3. If no prefix matches, return `PROFILE_UNKNOWN` and reject the import request with HTTP 422 and a descriptive error.

### Rationale

- Config-driven paths allow deployment-time reconfiguration without code changes.
- No database table required for format profiles — they are static config that changes only at deployment.
- Pattern: prefix match on path string is O(k) where k = number of profiles (always 3); trivially fast.

### Alternatives Considered

- Database table `input_format_profiles`: rejected — runtime DB storage for static config adds unnecessary overhead.
- File-name pattern detection: rejected — FR-004 explicitly requires folder path, not file name inspection.

---

## 3. Payment-to-Billing-Account Matching Algorithm

### Decision

Deterministic profile-aware matching using the identifier available in the imported payment, while keeping the matching engine extensible for additional configured algorithms. `AMBIGUOUS` is a supported business outcome whenever more than one billing account satisfies the currently configured rule set for a payment:

- **BANKPL**: compare `imported_payments.payer_account_id` to `billing_accounts.account_identifier` using exact trimmed comparison.
- **PAYPAL**: compare normalized `imported_payments.payer_iban` to normalized `billing_accounts.iban` using uppercase and whitespace removal.
- **CUSTCAN**: compare normalized `imported_payments.payer_tax_id` to normalized `billing_accounts.tax_identifier` using digit-only comparison to tolerate separators.
- **Additional configured algorithms**: future or deployment-specific matching rules may evaluate other business attributes and return multiple valid billing-account candidates for the same payment.

**Outcome assignment**:

| Source profile | Matching candidates | Outcome | Reason stored |
|----------------|---------------------|---------|---------------|
| BANKPL / PAYPAL / CUSTCAN | Exactly 1 active account | `MATCHED` | `"Matched on {identifierType}: {identifierValue}"` |
| BANKPL / PAYPAL / CUSTCAN | 0 active accounts | `UNMATCHED` | `"No billing account found for {identifierType}: {identifierValue}"` |
| BANKPL / PAYPAL / CUSTCAN | > 1 active accounts satisfying the configured matching rule set | `AMBIGUOUS` | `"Multiple billing accounts satisfy the configured matching conditions for this payment — count: {n}"` |

**Re-run behaviour**: When matching is re-executed, existing `payment_match_results` rows for affected payments are updated (upsert on `payment_id`). The `imported_payments.lifecycle_status` is also updated to reflect the new outcome.

### Rationale

- Each source profile exposes a different business identifier, so profile-aware matching avoids lossy normalization into a single overloaded field.
- Exact or normalized-equality matching provides the initial deterministic rule set for the prototype.
- The matching engine remains extensible for additional business algorithms so the system can support ordinary `AMBIGUOUS` outcomes without redesigning the data model.
- Explicit `AMBIGUOUS` status (not a silent first-match) exposes ordinary business cases where more than one billing account satisfies the configured matching conditions and requires operator review.

### Alternatives Considered

- Fuzzy/score-based matching: rejected — no tuning data available for prototype.
- Amount-based matching: rejected — amounts are not unique enough in batch files.
- ML-based entity resolution: clearly out of scope for prototype.

---

## 4. Output File Structure for Billing Handoff

### Decision

Output files are JSON format (`.json`), stored at:
```
/data/output/{payment_id}_{yyyyMMddHHmmss}.json
```

File content:
```json
{
  "handoff_request_id": "uuid",
  "payment_id": "uuid",
  "generated_at": "2026-03-25T14:30:00Z",
  "payment": {
    "source_profile": "BANKPL",
    "source_payment_id": "123456",
    "payer_account_id": "100200300",
    "payer_iban": null,
    "payer_tax_id": null,
    "payer_name": "string",
    "amount": "1234.56",
    "currency": "PLN",
    "payment_date": "2026-03-20",
    "source_file": "payments_batch_001.csv"
  },
  "billing_account": {
    "account_identifier": "string",
    "iban": "PL10105000997603123456789123",
    "tax_identifier": "1234567890",
    "customer_name": "string"
  }
}
```

Notes:
- `amount` is serialized as a string to preserve decimal precision (avoid IEEE 754 float issues).
- The file is written atomically (write to `.tmp` file, then rename) to avoid partial reads by downstream consumers.

### Rationale

- JSON is consistent with API communication contract; human-readable; easy to validate.
- Self-contained file (includes both payment and matched billing account fields) means the billing system needs no further lookups.
- Atomic write via temp-file rename prevents corrupt output file on disk-full or process crash.

### Alternatives Considered

- XML output: rejected — adds an unnecessary second serialization model when all inputs are already CSV and the output contract is file-based JSON.
- CSV output: rejected — hierarchical billing account context is awkward to flatten in CSV.

---

## 5. Database Schema Considerations

### Decision

**Shared PostgreSQL schema** (`public` schema, database `payment_billing_db`) per constitution §IV prototype exception.

**Logical ownership by service**:

| Service | Owns (migrations) | Reads from |
|---------|-------------------|------------|
| import-service | `input_files`, `imported_payments` | — |
| matching-service | `billing_accounts`, `payment_match_results` | `imported_payments` (read-only cross-service) |
| handoff-service | `handoff_requests`, `output_files` | `imported_payments`, `payment_match_results` (read-only) |
| all services | `application_logs` (write) | `application_logs` |

**Flyway versioning** (sequential, no collisions):
- `V1__import_init.sql` — import-service: `input_files`, `imported_payments`, `application_logs`
- `V2__matching_init.sql` — matching-service: `billing_accounts`, `payment_match_results`
- `V3__handoff_init.sql` — handoff-service: `handoff_requests`, `output_files`

Each service runs Flyway at startup against the same schema. Services apply only the migrations they own (by numeric version range, configured with `spring.flyway.baseline-version`). All migrations are backward compatible — no destructive DDL without a higher version migration to compensate.

### Rationale

- Shared schema eliminates cross-service REST calls for read-only cross-domain queries (e.g., handoff-service checking payment validation status before writing a handoff request).
- Constitution §IV explicitly permits this for prototypes, provided it is documented.
- Sequential Flyway versioning prevents concurrent migration conflicts when all services start simultaneously in Docker Compose.

### Alternatives Considered

- Per-service PostgreSQL schemas (`import`, `matching`, `handoff`): preferred by constitution for production; adds cross-schema join syntax and Flyway search_path complexity; deferred to full implementation.
- Separate databases per service: Docker Compose overhead and data copy for cross-domain reads; out of scope for prototype.

---

## 6. Handoff Eligibility Rules

### Decision

A payment is eligible for handoff if and only if **all four rules** are satisfied simultaneously:

| Rule ID | Check | Failure Message |
|---------|-------|-----------------|
| E1 | `imported_payments.validation_status = 'VALID'` | `"Payment has not passed validation (status: {status})"` |
| E2 | `imported_payments.lifecycle_status != 'HANDED_OFF'` | `"Payment has already been handed off"` |
| E3 | A `payment_match_results` row exists with `payment_id = {id}` and `match_status = 'MATCHED'` | `"Payment is not matched to a billing account (match status: {status})"` |
| E4 | No `handoff_requests` row exists with `payment_id = {id}` and `execution_status = 'SUCCESS'` | `"A successful handoff already exists for this payment"` |

If any rule fails, the handoff-service returns HTTP 422 with a structured JSON body:
```json
{
  "paymentId": "uuid",
  "eligible": false,
  "failedRules": ["E1", "E3"],
  "reasons": [
    "Payment has not passed validation (status: INVALID)",
    "Payment is not matched to a billing account (match status: UNMATCHED)"
  ]
}
```

### Rationale

- Four independent rules map directly to spec requirements (FR-013) and edge cases.
- E2 + E4 together prevent double-handoff from both the lifecycle status and the explicit request history.
- Structured failure response lets the frontend render specific reasons per rule (FR-013 "show a clear explanation").

---

## 7. Edge Case Handling Approaches

| # | Edge Case | Handling |
|---|-----------|----------|
| 1 | Same file imported twice | `input_files` has a unique constraint on `(file_name, directory_path)`; second import attempt → HTTP 409 Conflict: `"File already imported: {name}"` |
| 2 | Empty file / headers-only file | Parser reads zero payment records; import completes with `import_status = 'COMPLETED_EMPTY'`, `record_count = 0`; UI shows informational message |
| 3 | File path matches no profile | `FileDiscoveryService.detectFormat()` returns `PROFILE_UNKNOWN`; HTTP 422 before any DB write: `"File path does not match any configured CSV input profile"` |
| 4 | Content does not match folder profile | Parser throws `FormatParseException`; entire file marked `import_status = 'FAILED'`; `input_files.error_message` populated; HTTP 422 returned to UI |
| 5 | Mixed valid/invalid records | Partial-success: valid records inserted `validation_status = 'VALID'`; invalid records inserted `validation_status = 'INVALID'` + reason; `import_status = 'COMPLETED_PARTIAL'` (FR-018) |
| 6 | Billing account list empty at match time | Matching runs — all payments receive `UNMATCHED` with reason `"No billing accounts configured in system"`; operation completes without error |
| 7 | Payment matches multiple billing accounts | `AMBIGUOUS` status assigned; no account linked; `match_reason` lists all candidate account identifiers or rule outputs; operator must resolve the ambiguity and re-run matching |
| 8 | Handoff requested multiple times | Repeated handoff attempts are recorded for audit with `eligibility_result = 'INELIGIBLE'` and `execution_status = 'SKIPPED'`; no new output file is created; HTTP 422 is returned with a clear explanation |
| 9 | Output directory unavailable / full | `OutputFileGenerator` catches `IOException`; `handoff_requests.execution_status = 'FAILED'`; `handoff_requests.eligibility_reason` stores I/O error message; HTTP 500 surfaced to UI with actionable message |

---

## 8. Inter-Service Communication Patterns

### Decision

All three services communicate with the shared PostgreSQL database directly (shared schema). No inter-service REST calls are needed for data reads within the core processing flows. The REST APIs exposed by each service are consumed exclusively by the React frontend. This is a documented prototype exception aligned with constitution Principles I and IV.

**Exception — future consideration**: If services need to be decoupled (per-service schema), handoff-service would call import-service GET `/api/v1/payments/{id}` and matching-service GET `/api/v1/payments/{id}/match` to obtain cross-domain data. Retry logic (max 3, 1s backoff) and 5s timeout would apply per constitution §II.4. This is pre-documented for migration to full implementation.

### Rationale

- Shared schema eliminates 2–3 inter-service HTTP hops per handoff eligibility check.
- CORS is configured only for `http://localhost:3000` on all three backend services (constitution §II.4).

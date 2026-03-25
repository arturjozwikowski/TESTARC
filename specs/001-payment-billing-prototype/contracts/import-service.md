# REST API Contract: import-service

**Service**: import-service  
**Port**: 8001  
**Base URL**: `http://localhost:8001/api/v1`  
**Version**: v1  
**Date**: 2026-03-25

CORS is enabled only for `http://localhost:3000`.  
All request and response bodies are `application/json` unless specified otherwise.  
All IDs are UUIDs. All timestamps are ISO 8601 UTC (e.g., `2026-03-25T14:30:00Z`).

---

## Endpoints

### GET /files

List all input files discovered in the configured source directories.

**Request**: no body  
**Query parameters**: none (pagination may be added in future versions)

**Response 200 OK**:
```json
[
  {
    "id": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
    "fileName": "bankpl_20260325.csv",
    "directoryPath": "/data/input/bankpl",
    "formatType": "BANKPL",
    "importStatus": "COMPLETED",
    "recordCount": 42,
    "validCount": 40,
    "invalidCount": 2,
    "importedAt": "2026-03-25T14:30:00Z",
    "createdAt": "2026-03-25T14:00:00Z"
  }
]
```

**Status codes**:
| Code | Meaning |
|------|---------|
| 200 | Success — list returned (empty array if no files found) |
| 500 | Internal error reading directory |

---

### GET /files/{fileId}

Get details for a single input file, including all imported payment records associated with it.

**Path parameter**: `fileId` — UUID of the input file

**Request**: no body

**Response 200 OK**:
```json
{
  "id": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "fileName": "bankpl_20260325.csv",
  "directoryPath": "/data/input/bankpl",
  "formatType": "BANKPL",
  "importStatus": "COMPLETED_PARTIAL",
  "recordCount": 5,
  "validCount": 3,
  "invalidCount": 2,
  "importedAt": "2026-03-25T14:30:00Z",
  "errorMessage": null,
  "payments": [
    {
      "id": "a1b2c3d4-0000-0000-0000-000000000001",
      "sourceProfile": "BANKPL",
      "sourcePaymentId": "1001",
      "payerAccountId": "2001",
      "payerIban": null,
      "payerTaxId": null,
      "payerName": "John Smith",
      "amount": "1234.56",
      "currency": "PLN",
      "paymentDate": "2026-03-20",
      "validationStatus": "VALID",
      "validationMessage": null,
      "lifecycleStatus": "IMPORTED"
    },
    {
      "id": "a1b2c3d4-0000-0000-0000-000000000002",
      "sourceProfile": "BANKPL",
      "sourcePaymentId": null,
      "payerAccountId": null,
      "payerIban": null,
      "payerTaxId": null,
      "payerName": "Malformed Record",
      "amount": null,
      "currency": null,
      "paymentDate": null,
      "validationStatus": "INVALID",
      "validationMessage": "Missing required fields for BANKPL profile: id, payer_id, amount, currency",
      "lifecycleStatus": "IMPORTED"
    }
  ]
}
```

**Status codes**:
| Code | Meaning |
|------|---------|
| 200 | Success |
| 404 | No input file found with the given ID |

---

### POST /files/{fileId}/import

Trigger import of payments from the specified input file into the database. Idempotency: a file that has already been imported successfully returns 409.

A repeated import attempt for a file that already completed successfully must not create new payment records and must return 409 Conflict.

**Path parameter**: `fileId` — UUID of the input file to import

**Request**: no body

**Response 200 OK** (import completed, at least partially):
```json
{
  "fileId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "importStatus": "COMPLETED",
  "recordCount": 42,
  "validCount": 42,
  "invalidCount": 0,
  "importedAt": "2026-03-25T14:30:00Z"
}
```

**Response 200 OK** (partial success — FR-018):
```json
{
  "fileId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "importStatus": "COMPLETED_PARTIAL",
  "recordCount": 5,
  "validCount": 3,
  "invalidCount": 2,
  "importedAt": "2026-03-25T14:31:00Z"
}
```

**Response 422 Unprocessable Entity** (profile unknown or parse failure):
```json
{
  "error": "IMPORT_FAILED",
  "message": "File path does not match any configured CSV input profile",
  "fileId": "3fa85f64-5717-4562-b3fc-2c963f66afa6"
}
```

**Response 409 Conflict** (file already imported):
```json
{
  "error": "ALREADY_IMPORTED",
  "message": "File already imported: bankpl_20260325.csv",
  "fileId": "3fa85f64-5717-4562-b3fc-2c963f66afa6"
}
```

**Status codes**:
| Code | Meaning |
|------|---------|
| 200 | Import completed (COMPLETED, COMPLETED_PARTIAL, or COMPLETED_EMPTY) |
| 404 | Input file not found |
| 409 | File already imported |
| 422 | Profile unknown, content parse failure, or empty/headers-only file with profile-specific validation error |
| 500 | Unexpected internal error |

---

### GET /payments/{paymentId}

Get details for a single imported payment record.

**Path parameter**: `paymentId` — UUID of the imported payment

**Request**: no body

**Response 200 OK**:
```json
{
  "id": "a1b2c3d4-0000-0000-0000-000000000001",
  "inputFileId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "sourceProfile": "PAYPAL",
  "sourcePaymentId": "PP-1001",
  "payerAccountId": null,
  "payerIban": "PL10105000997603123456789123",
  "payerTaxId": null,
  "payerName": "John Smith",
  "amount": "1234.56",
  "currency": null,
  "paymentDate": "2026-03-20",
  "rawData": { "id": "PP-1001", "iban": "PL10105000997603123456789123" },
  "validationStatus": "VALID",
  "validationMessage": null,
  "lifecycleStatus": "MATCHED",
  "createdAt": "2026-03-25T14:30:00Z",
  "updatedAt": "2026-03-25T15:00:00Z"
}
```

**Status codes**:
| Code | Meaning |
|------|---------|
| 200 | Success |
| 404 | No payment found with the given ID |

---

### GET /logs

List application log events generated across import, matching, and handoff flows.

**Request**: no body

**Query parameters**:
- `serviceName` (optional): `import-service` | `matching-service` | `handoff-service`
- `entityType` (optional): `InputFile` | `ImportedPayment` | `BillingAccount` | `HandoffRequest` | `OutputFile`
- `entityId` (optional): UUID
- `outcome` (optional): `SUCCESS` | `FAILURE` | `PARTIAL` | `SKIPPED`
- `from` (optional): ISO 8601 UTC timestamp
- `to` (optional): ISO 8601 UTC timestamp

**Response 200 OK**:
```json
[
  {
    "id": "a1000000-0000-0000-0000-000000000001",
    "eventType": "HANDOFF_SUCCESS",
    "eventTimestamp": "2026-03-25T16:00:00Z",
    "serviceName": "handoff-service",
    "entityType": "ImportedPayment",
    "entityId": "a1b2c3d4-0000-0000-0000-000000000001",
    "outcome": "SUCCESS",
    "message": "Output file generated successfully",
    "traceId": "trace-001"
  }
]
```

**Status codes**:
| Code | Meaning |
|------|---------|
| 200 | Success |
| 400 | Invalid filter values |

---

## Error Response Format

All error responses follow this structure:
```json
{
  "error": "ERROR_CODE",
  "message": "Human-readable explanation",
  "fileId": "uuid (when applicable)",
  "paymentId": "uuid (when applicable)"
}
```

# REST API Contract: handoff-service

**Service**: handoff-service  
**Port**: 8003  
**Base URL**: `http://localhost:8003/api/v1`  
**Version**: v1  
**Date**: 2026-03-25

CORS is enabled only for `http://localhost:3000`.  
All request and response bodies are `application/json`.  
All IDs are UUIDs. All timestamps are ISO 8601 UTC.

---

## Endpoints

---

### Handoff Requests

#### POST /handoffs

Request handoff of a specified payment to the billing system. Eligibility is evaluated before file generation. Ineligible requests are recorded but no output file is generated.

If the payment was already handed off successfully, the service records a new ineligible handoff attempt for audit history, returns 422 Unprocessable Entity, and does not generate a new output file.

**Request body**:
```json
{
  "paymentId": "a1b2c3d4-0000-0000-0000-000000000001"
}
```

**Response 201 Created** (eligible — output file generated):
```json
{
  "handoffRequestId": "h1000000-0000-0000-0000-000000000001",
  "paymentId": "a1b2c3d4-0000-0000-0000-000000000001",
  "requestedAt": "2026-03-25T16:00:00Z",
  "eligibilityResult": "ELIGIBLE",
  "executionStatus": "SUCCESS",
  "outputFile": {
    "id": "f1000000-0000-0000-0000-000000000001",
    "fileName": "a1b2c3d4-0000-0000-0000-000000000001_20260325160000.json",
    "filePath": "/data/output/a1b2c3d4-0000-0000-0000-000000000001_20260325160000.json",
    "createdAt": "2026-03-25T16:00:00Z"
  }
}
```

**Response 422 Unprocessable Entity** (ineligible payment — FR-013):
```json
{
  "handoffRequestId": "h1000000-0000-0000-0000-000000000002",
  "paymentId": "a1b2c3d4-0000-0000-0000-000000000002",
  "requestedAt": "2026-03-25T16:01:00Z",
  "eligible": false,
  "failedRules": ["E1", "E3"],
  "reasons": [
    "Payment has not passed validation (status: INVALID)",
    "Payment is not matched to a billing account (match status: UNMATCHED)"
  ],
  "executionStatus": "SKIPPED"
}
```

**Response 500 Internal Server Error** (I/O failure during file generation):
```json
{
  "handoffRequestId": "h1000000-0000-0000-0000-000000000003",
  "paymentId": "a1b2c3d4-0000-0000-0000-000000000001",
  "requestedAt": "2026-03-25T16:02:00Z",
  "eligibilityResult": "ELIGIBLE",
  "executionStatus": "FAILED",
  "error": "OUTPUT_WRITE_FAILED",
  "message": "Unable to write output file: No space left on device"
}
```

**Status codes**:
| Code | Meaning |
|------|---------|
| 201 | Handoff succeeded; output file created |
| 400 | Missing or invalid paymentId |
| 404 | Payment not found |
| 422 | Payment does not meet eligibility rules; see `failedRules` and `reasons` |
| 500 | Internal error (e.g., output directory unavailable) |

---

#### GET /handoffs/{handoffRequestId}

Get details of a specific handoff request by its ID.

**Path parameter**: `handoffRequestId` — UUID

**Response 200 OK**:
```json
{
  "handoffRequestId": "h1000000-0000-0000-0000-000000000001",
  "paymentId": "a1b2c3d4-0000-0000-0000-000000000001",
  "requestedAt": "2026-03-25T16:00:00Z",
  "eligibilityResult": "ELIGIBLE",
  "eligibilityReason": null,
  "executionStatus": "SUCCESS",
  "outputFile": {
    "id": "f1000000-0000-0000-0000-000000000001",
    "fileName": "a1b2c3d4-0000-0000-0000-000000000001_20260325160000.json",
    "filePath": "/data/output/a1b2c3d4-0000-0000-0000-000000000001_20260325160000.json",
    "createdAt": "2026-03-25T16:00:00Z"
  },
  "createdAt": "2026-03-25T16:00:00Z",
  "updatedAt": "2026-03-25T16:00:00Z"
}
```

**Status codes**:
| Code | Meaning |
|------|---------|
| 200 | Success |
| 404 | Handoff request not found |

---

#### GET /handoffs

List all handoff requests, optionally filtered by payment.

**Query parameters**:
- `paymentId` (optional): UUID — filter to requests for a specific payment.
- `executionStatus` (optional): `PENDING` \| `SUCCESS` \| `FAILED` \| `SKIPPED` — filter by execution status.

**Response 200 OK**:
```json
[
  {
    "handoffRequestId": "h1000000-0000-0000-0000-000000000001",
    "paymentId": "a1b2c3d4-0000-0000-0000-000000000001",
    "requestedAt": "2026-03-25T16:00:00Z",
    "eligibilityResult": "ELIGIBLE",
    "executionStatus": "SUCCESS",
    "outputFileId": "f1000000-0000-0000-0000-000000000001"
  }
]
```

**Status codes**:
| Code | Meaning |
|------|---------|
| 200 | Success (empty array if no requests match filters) |

---

### Output Files

#### GET /output-files

List all generated output files.

**Query parameters**:
- `paymentId` (optional): UUID — filter output files for a specific payment.

**Response 200 OK**:
```json
[
  {
    "id": "f1000000-0000-0000-0000-000000000001",
    "paymentId": "a1b2c3d4-0000-0000-0000-000000000001",
    "fileName": "a1b2c3d4-0000-0000-0000-000000000001_20260325160000.json",
    "filePath": "/data/output/a1b2c3d4-0000-0000-0000-000000000001_20260325160000.json",
    "generationResult": "SUCCESS",
    "generationMessage": null,
    "createdAt": "2026-03-25T16:00:00Z"
  }
]
```

**Status codes**:
| Code | Meaning |
|------|---------|
| 200 | Success (empty array if no output files exist) |

---

#### GET /output-files/{outputFileId}

Get metadata for a single output file.

**Path parameter**: `outputFileId` — UUID

**Response 200 OK**:
```json
{
  "id": "f1000000-0000-0000-0000-000000000001",
  "paymentId": "a1b2c3d4-0000-0000-0000-000000000001",
  "fileName": "a1b2c3d4-0000-0000-0000-000000000001_20260325160000.json",
  "filePath": "/data/output/a1b2c3d4-0000-0000-0000-000000000001_20260325160000.json",
  "generationResult": "SUCCESS",
  "generationMessage": null,
  "createdAt": "2026-03-25T16:00:00Z"
}
```

**Status codes**:
| Code | Meaning |
|------|---------|
| 200 | Success |
| 404 | Output file record not found |

---

### Eligibility Check (read-only)

#### GET /handoffs/eligibility/{paymentId}

Check handoff eligibility for a payment without creating a handoff request. Used by the frontend to show or hide the handoff action button before the operator attempts it.

**Path parameter**: `paymentId` — UUID of the imported payment

**Response 200 OK** (eligible):
```json
{
  "paymentId": "a1b2c3d4-0000-0000-0000-000000000001",
  "eligible": true,
  "failedRules": [],
  "reasons": []
}
```

**Response 200 OK** (ineligible):
```json
{
  "paymentId": "a1b2c3d4-0000-0000-0000-000000000002",
  "eligible": false,
  "failedRules": ["E2"],
  "reasons": ["Payment has already been handed off"]
}
```

**Status codes**:
| Code | Meaning |
|------|---------|
| 200 | Eligibility evaluated; see `eligible` field for result |
| 404 | Payment not found |

---

## Eligibility Rules Reference

| Rule ID | Condition | Message when failed |
|---------|-----------|---------------------|
| E1 | `validation_status = 'VALID'` | `"Payment has not passed validation (status: {status})"` |
| E2 | `lifecycle_status != 'HANDED_OFF'` | `"Payment has already been handed off"` |
| E3 | `payment_match_results.match_status = 'MATCHED'` | `"Payment is not matched to a billing account (match status: {status})"` |
| E4 | No successful handoff request exists | `"A successful handoff already exists for this payment"` |

---

## Error Response Format

All error responses follow this structure:
```json
{
  "error": "ERROR_CODE",
  "message": "Human-readable explanation",
  "paymentId": "uuid (when applicable)",
  "failedRules": ["E1", "E3"],
  "reasons": ["..."]
}
```

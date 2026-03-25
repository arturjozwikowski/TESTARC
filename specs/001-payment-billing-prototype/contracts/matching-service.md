# REST API Contract: matching-service

**Service**: matching-service  
**Port**: 8002  
**Base URL**: `http://localhost:8002/api/v1`  
**Version**: v1  
**Date**: 2026-03-25

CORS is enabled only for `http://localhost:3000`.  
All request and response bodies are `application/json`.  
All IDs are UUIDs. All timestamps are ISO 8601 UTC.

---

## Endpoints

---

### Billing Accounts

#### GET /billing-accounts

List all billing accounts.

**Request**: no body  
**Query parameters**:
- `status` (optional): filter by `ACTIVE` or `INACTIVE`. Defaults to all.

**Response 200 OK**:
```json
[
  {
    "id": "b1000000-0000-0000-0000-000000000001",
    "accountIdentifier": "BA-001",
    "customerName": "Acme Corp",
    "iban": "PL10105000997603123456789123",
    "taxIdentifier": "1234567890",
    "status": "ACTIVE",
    "createdAt": "2026-03-25T10:00:00Z",
    "updatedAt": "2026-03-25T10:00:00Z"
  }
]
```

**Status codes**:
| Code | Meaning |
|------|---------|
| 200 | Success (empty array if no accounts exist) |

---

#### GET /billing-accounts/{accountId}

Get a single billing account by ID.

**Path parameter**: `accountId` — UUID

**Response 200 OK**:
```json
{
  "id": "b1000000-0000-0000-0000-000000000001",
  "accountIdentifier": "BA-001",
  "customerName": "Acme Corp",
  "iban": "PL10105000997603123456789123",
  "taxIdentifier": "1234567890",
  "status": "ACTIVE",
  "createdAt": "2026-03-25T10:00:00Z",
  "updatedAt": "2026-03-25T10:00:00Z"
}
```

**Status codes**:
| Code | Meaning |
|------|---------|
| 200 | Success |
| 404 | Account not found |

---

#### POST /billing-accounts

Create a new billing account.

**Request body**:
```json
{
  "accountIdentifier": "BA-002",
  "customerName": "Beta Ltd",
  "iban": "PL27114020040000300201355387",
  "taxIdentifier": "9876543210",
  "status": "ACTIVE"
}
```

**Field rules**:
- `accountIdentifier`: required, must be unique.
- `iban`: required, must be unique.
- `taxIdentifier`: required, must be unique.
- `status`: optional, defaults to `ACTIVE`.
- `customerName`: optional.

**Response 201 Created**:
```json
{
  "id": "b2000000-0000-0000-0000-000000000002",
  "accountIdentifier": "BA-002",
  "customerName": "Beta Ltd",
  "iban": "PL27114020040000300201355387",
  "taxIdentifier": "9876543210",
  "status": "ACTIVE",
  "createdAt": "2026-03-25T11:00:00Z",
  "updatedAt": "2026-03-25T11:00:00Z"
}
```

**Response 400 Bad Request** (validation error):
```json
{
  "error": "VALIDATION_ERROR",
  "message": "accountIdentifier is required",
  "fields": ["accountIdentifier"]
}
```

**Response 409 Conflict** (duplicate accountIdentifier):
```json
{
  "error": "DUPLICATE_ACCOUNT",
  "message": "A billing account with identifier 'BA-002' already exists"
}
```

**Status codes**:
| Code | Meaning |
|------|---------|
| 201 | Account created |
| 400 | Missing or invalid required fields |
| 409 | Duplicate account identifier, IBAN, or tax identifier |

---

#### PUT /billing-accounts/{accountId}

Replace all mutable fields of an existing billing account.

**Path parameter**: `accountId` — UUID

**Request body** (same structure as POST):
```json
{
  "accountIdentifier": "BA-002",
  "customerName": "Beta Ltd Updated",
  "iban": "PL27114020040000300201355387",
  "taxIdentifier": "9876543210",
  "status": "ACTIVE"
}
```

**Response 200 OK**: returns updated account (same shape as GET /billing-accounts/{id})

**Status codes**:
| Code | Meaning |
|------|---------|
| 200 | Account updated |
| 400 | Missing or invalid required fields |
| 404 | Account not found |
| 409 | Duplicate accountIdentifier, IBAN, or taxIdentifier |

---

#### DELETE /billing-accounts/{accountId}

Delete a billing account. Deletion is blocked if the account has active MATCHED payment results.

**Path parameter**: `accountId` — UUID

**Response 204 No Content**: account deleted.

**Response 409 Conflict** (account has linked match results):
```json
{
  "error": "ACCOUNT_IN_USE",
  "message": "Cannot delete billing account BA-002: it is referenced by 3 matched payment(s). Remove matches first or update payments."
}
```

**Status codes**:
| Code | Meaning |
|------|---------|
| 204 | Account deleted |
| 404 | Account not found |
| 409 | Account referenced by matched payments |

---

### Matching

#### POST /matching/run

Execute payment-to-billing-account matching for all imported payments that are not yet MATCHED or HANDED_OFF. Matching uses `payerAccountId` for BANKPL, `payerIban` for PAYPAL, and `payerTaxId` for CUSTCAN. Re-running updates existing match results.

**Request**: no body

**Response 200 OK**:
```json
{
  "executedAt": "2026-03-25T15:00:00Z",
  "totalPaymentsEvaluated": 40,
  "matched": 35,
  "unmatched": 3,
  "ambiguous": 2
}
```

**Status codes**:
| Code | Meaning |
|------|---------|
| 200 | Matching run completed (always returns 200 even if zero matches found) |
| 500 | Unexpected internal error |

---

#### GET /matching/results/{paymentId}

Get the current match result for a specific payment.

**Path parameter**: `paymentId` — UUID of the imported payment

**Response 200 OK**:
```json
{
  "id": "m1000000-0000-0000-0000-000000000001",
  "paymentId": "a1b2c3d4-0000-0000-0000-000000000001",
  "billingAccountId": "b1000000-0000-0000-0000-000000000001",
  "billingAccountIdentifier": "BA-001",
  "matchStatus": "MATCHED",
  "matchReason": "Matched on IBAN: PL10105000997603123456789123",
  "matchedAt": "2026-03-25T15:00:00Z",
  "createdAt": "2026-03-25T15:00:00Z",
  "updatedAt": "2026-03-25T15:00:00Z"
}
```

**Response 200 OK** (unmatched example):
```json
{
  "id": "m1000000-0000-0000-0000-000000000002",
  "paymentId": "a1b2c3d4-0000-0000-0000-000000000003",
  "billingAccountId": null,
  "billingAccountIdentifier": null,
  "matchStatus": "UNMATCHED",
  "matchReason": "No billing account found for tax identifier: 1234567890",
  "matchedAt": null,
  "createdAt": "2026-03-25T15:00:00Z",
  "updatedAt": "2026-03-25T15:00:00Z"
}
```

**Status codes**:
| Code | Meaning |
|------|---------|
| 200 | Match result found |
| 404 | No match result exists for this payment (matching has not been run yet) |

---

## Error Response Format

All error responses follow this structure:
```json
{
  "error": "ERROR_CODE",
  "message": "Human-readable explanation",
  "fields": ["field1", "field2"]
}
```

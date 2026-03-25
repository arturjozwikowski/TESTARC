# Quickstart: Payment Import and Billing Handoff Prototype

**Feature**: 001-payment-billing-prototype  
**Date**: 2026-03-25

---

## Prerequisites

| Tool | Minimum Version | Purpose |
|------|-----------------|---------|
| Docker | 24.x | Container runtime |
| Docker Compose | v2.x (`docker compose`) | Service orchestration |
| Git | 2.x | Repository checkout |
| Java 21 | JDK 21 (for local dev only) | Build services without Docker |
| Node.js | 20 LTS (for local dev only) | Build frontend without Docker |
| Maven | 3.9+ (for local dev only) | Build Java services |

> Docker Compose is sufficient to run the full stack. Java and Node.js are only needed for development and running tests outside containers.

---

## Repository Structure Overview

```
TESTARC/
├── services/
│   ├── import-service/      # Spring Boot, port 8001 — file ingestion
│   ├── matching-service/    # Spring Boot, port 8002 — billing account management and matching
│   └── handoff-service/     # Spring Boot, port 8003 — eligibility check and output file generation
├── frontend/                # React + TypeScript (Vite), port 3000
├── data/
│   ├── input/
│   │   ├── bankpl/          # Place BANKPL CSV files here
│   │   ├── paypal/          # Place PAYPAL CSV files here
│   │   └── custcan/         # Place CUSTCAN CSV files here
│   └── output/              # Handoff output files are written here by the system
├── docker-compose.yml
└── specs/
    └── 001-payment-billing-prototype/
```

---

## Starting the Full Stack with Docker Compose

### 1. Clone the repository (if not already done)
```bash
git clone <repository-url>
cd TESTARC
```

### 2. Create the required directories and environment file
```bash
mkdir -p data/input/bankpl data/input/paypal data/input/custcan data/output
cp .env.example .env        # copy and edit if needed (see Environment Variables below)
```

### 3. Build and start all services
```bash
docker compose up --build
```

This starts:
- PostgreSQL 14 on `localhost:5432`
- import-service on `localhost:8001`
- matching-service on `localhost:8002`
- handoff-service on `localhost:8003`
- React frontend on `localhost:3000`

On first start, Flyway migrations run automatically in dependency order (import-service applies V1, matching-service applies V2, handoff-service applies V3).

### 4. Start in detached mode (optional)
```bash
docker compose up --build -d
docker compose logs -f        # stream logs from all services
```

### 5. Stop all services
```bash
docker compose down
```

To remove all data (including PostgreSQL volumes):
```bash
docker compose down -v
```

---

## Environment Variables

All variables are defined in `.env` at the repository root and loaded by `docker-compose.yml`.

| Variable | Default | Description |
|----------|---------|-------------|
| `POSTGRES_DB` | `payment_billing_db` | PostgreSQL database name |
| `POSTGRES_USER` | `app_user` | PostgreSQL username |
| `POSTGRES_PASSWORD` | *(set in .env)* | PostgreSQL password — **never commit to Git** |
| `IMPORT_SERVICE_PORT` | `8001` | Host port for import-service |
| `MATCHING_SERVICE_PORT` | `8002` | Host port for matching-service |
| `HANDOFF_SERVICE_PORT` | `8003` | Host port for handoff-service |
| `FRONTEND_PORT` | `3000` | Host port for React frontend |
| `INPUT_BASE_PATH_BANKPL` | `/data/input/bankpl` | Container-internal path for BANKPL CSV files |
| `INPUT_BASE_PATH_PAYPAL` | `/data/input/paypal` | Container-internal path for PAYPAL CSV files |
| `INPUT_BASE_PATH_CUSTCAN` | `/data/input/custcan` | Container-internal path for CUSTCAN CSV files |
| `OUTPUT_BASE_PATH` | `/data/output` | Container-internal path for handoff output files |

Example `.env.example` (committed to repository with placeholder password):
```dotenv
POSTGRES_DB=payment_billing_db
POSTGRES_USER=app_user
POSTGRES_PASSWORD=change_me_in_local_env
IMPORT_SERVICE_PORT=8001
MATCHING_SERVICE_PORT=8002
HANDOFF_SERVICE_PORT=8003
FRONTEND_PORT=3000
INPUT_BASE_PATH_BANKPL=/data/input/bankpl
INPUT_BASE_PATH_PAYPAL=/data/input/paypal
INPUT_BASE_PATH_CUSTCAN=/data/input/custcan
OUTPUT_BASE_PATH=/data/output
```

---

## Placing Input Files

The `data/` directory is mounted into the service containers. Place files in the correct subdirectory to match the desired format profile:

| Profile | Host directory (relative to repo root) | Example file name |
|---------|-----------------------------------------|-------------------|
| BANKPL | `data/input/bankpl/` | `bankpl_20260325.csv` |
| PAYPAL | `data/input/paypal/` | `paypal_20260325.csv` |
| CUSTCAN | `data/input/custcan/` | `custcan_20260325.csv` |

**BANKPL CSV format** (UTF-8, header row required):
```
id,payer_id,payer_name,amount,date,currency
1001,2001,John Smith,1234.56,2026-03-20,PLN
1002,2002,Jane Doe,500.00,2026-03-21,EUR
```

**PAYPAL CSV format** (UTF-8, header row required):
```
id,date,iban,payer_name,amount
PP-1001,2026-03-20,PL10105000997603123456789123,John Smith,1234.56
PP-1002,2026-03-21,PL27114020040000300201355387,Jane Doe,500.00
```

**CUSTCAN CSV format** (UTF-8, header row required):
```
id,date,taxId,amount
CC-1001,2026-03-20,123-456-32-18,1234.56
CC-1002,2026-03-21,9876543210,500.00
```

Generated handoff output files are written automatically to `data/output/` by the system.

---

## Accessing the Frontend

Open a desktop browser (Chrome, Firefox, or Edge, latest version) and navigate to:

```
http://localhost:3000
```

Navigation menu links available from the home page:
- **Home** — overview and navigation
- **Files List** — browse and trigger import of local input files
- **File Details** — view payments from a specific file, per-record import outcomes
- **Billing Accounts** — create, view, update, and delete billing accounts
- **Payment Details** — view payment status, match result, handoff history; trigger handoff
- **Logs** — paginated application event log

---

## Verifying Service Health

All three backend services expose a Spring Boot Actuator health endpoint:

```bash
# import-service
curl http://localhost:8001/actuator/health

# matching-service
curl http://localhost:8002/actuator/health

# handoff-service
curl http://localhost:8003/actuator/health
```

Expected response when healthy:
```json
{
  "status": "UP",
  "components": {
    "db": { "status": "UP" },
    "diskSpace": { "status": "UP" }
  }
}
```

If a service shows `"status": "DOWN"` with `db` component failing, PostgreSQL has not yet accepted connections. Retry after a few seconds or check `docker compose logs postgres`.

---

## Running Tests (Development)

### Backend (requires Java 21 + Maven + Docker for Testcontainers)
```bash
# Run all tests for a single service
cd services/import-service
mvn verify

# Run tests for all services from repo root
mvn verify --file services/import-service/pom.xml
mvn verify --file services/matching-service/pom.xml
mvn verify --file services/handoff-service/pom.xml
```

### Frontend (requires Node.js 20 LTS)
```bash
cd frontend
npm install
npm test
```

---

## Troubleshooting

| Symptom | Likely Cause | Resolution |
|---------|-------------|------------|
| Service shows `db { status: DOWN }` | PostgreSQL not ready yet | Wait a few seconds; `docker compose logs postgres` |
| File not visible on Files List page | File placed in wrong input subdirectory | Move file to the correct `data/input/{bankpl\|paypal\|custcan}/` folder |
| Import fails with `PROFILE_UNKNOWN` | File path does not match any configured profile | Check `INPUT_BASE_PATH_*` env variables |
| Import fails with parse error | File content does not match the CSV column set for its folder | Validate headers and sample structures above |
| Handoff blocked with eligibility error | Payment not VALID or not MATCHED | Check File Details for validation errors; run or re-run matching |
| Output file not generated | `data/output/` directory missing or not writable | `mkdir -p data/output && chmod 777 data/output` |

---

## Sample Data Files

### BANKPL — `data/input/bankpl/sample_bankpl.csv`
```csv
id,payer_id,amount,date,currency,payer_name
BP001,BA-001,1500.00,2024-01-15,PLN,Acme Corp
BP002,BA-002,250.50,2024-01-15,EUR,Beta Ltd
BP003,INVALID,,2024-01-15,PLN,Missing Amount
```

### PAYPAL — `data/input/paypal/sample_paypal.csv`
```csv
id,date,iban,amount,payer_name
PP001,2024-01-16,PL10105000997603123456789123,300.00,Gamma SA
PP002,2024-01-16,PL27114020040000300201355387,75.25,Delta Co
```

### CUSTCAN — `data/input/custcan/sample_custcan.csv`
```csv
id,date,taxid,amount,currency,payer_name
CC001,2024-01-17,1234567890,900.00,PLN,Epsilon LLC
CC002,2024-01-17,9876543210,450.00,PLN,Zeta GmbH
```

### Corresponding Billing Accounts (create via API)
```bash
# Create BANKPL account
curl -s -X POST http://localhost:8002/api/v1/billing-accounts \
  -H "Content-Type: application/json" \
  -d '{"accountIdentifier":"BA-001","customerName":"Acme Corp","iban":"PL10105000997603123456789123","taxIdentifier":"1234567890","status":"ACTIVE"}'

# Create PAYPAL account
curl -s -X POST http://localhost:8002/api/v1/billing-accounts \
  -H "Content-Type: application/json" \
  -d '{"accountIdentifier":"BA-002","customerName":"Gamma SA","iban":"PL10105000997603123456789123","taxIdentifier":"9999999999","status":"ACTIVE"}'
```

---

## End-to-End Traceability Scenario

Full trace from source file → payment → match → handoff → output file → logs:

```bash
# 1. Place sample files in input directories
mkdir -p data/input/bankpl data/input/paypal data/input/custcan data/output

# 2. Start stack
cp .env.example .env
docker compose up -d

# 3. Import files (triggers discovery + import)
curl -s http://localhost:8001/api/v1/files | jq '.[].id' | head -1 | \
  xargs -I{} curl -s -X POST http://localhost:8001/api/v1/files/{}/import

# 4. Create a billing account
curl -s -X POST http://localhost:8002/api/v1/billing-accounts \
  -H "Content-Type: application/json" \
  -d '{"accountIdentifier":"BA-001","customerName":"Acme Corp","iban":"PL10105000997603123456789123","taxIdentifier":"1234567890"}'

# 5. Run matching
curl -s -X POST http://localhost:8002/api/v1/matching/run | jq .

# 6. Get a matched payment ID
PAYMENT_ID=$(curl -s http://localhost:8001/api/v1/files | jq -r '.[0].payments[0].id // empty')

# 7. Request handoff
curl -s -X POST http://localhost:8003/api/v1/handoffs \
  -H "Content-Type: application/json" \
  -d "{\"paymentId\":\"$PAYMENT_ID\"}" | jq .

# 8. Check output file was created
ls data/output/

# 9. View application logs
curl -s "http://localhost:8001/api/v1/logs?outcome=SUCCESS" | jq '.[] | .eventType'
```

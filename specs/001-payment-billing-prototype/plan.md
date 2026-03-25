# Implementation Plan: Payment Import and Billing Handoff Prototype

**Branch**: `001-payment-billing-prototype` | **Date**: 2026-03-25 | **Spec**: [specs/001-payment-billing-prototype/spec.md](spec.md)  
**Input**: Feature specification from `/specs/001-payment-billing-prototype/spec.md`

## Summary

Prototype web application for loading payment files from local folders using three CSV column profiles (BANKPL, PAYPAL, CUSTCAN), converting and validating them into a normalized database structure, matching payments to billing accounts with explicit `MATCHED`, `UNMATCHED`, and `AMBIGUOUS` outcomes, and generating local output files representing billing handoff. Three independently deployable Spring Boot microservices (import, matching, handoff) expose REST APIs to the React frontend. In this prototype, cross-service domain coordination is performed through a documented shared PostgreSQL schema instead of inter-service REST calls. The matching design starts with deterministic identifier-based rules and must remain extensible for additional algorithms that may yield multiple valid billing-account candidates. Operators use the browser UI to trigger all processing steps and monitor outcomes.

## Technical Context

**Language/Version**: Java 21 (backend microservices); TypeScript 5.x / Node.js 20 LTS (React frontend, chosen as the implementation language for the web UI)  
**Primary Dependencies**: Spring Boot 3.x, Spring Data JPA (Hibernate 6), Spring Web MVC, Spring Retry 3.x, OpenCSV 5.x, Jackson 2.x, Flyway 10.x, HikariCP; React 18, React Router 6, Axios, Vite 5  
**Storage**: PostgreSQL 14+ (shared schema `public`, database `payment_billing_db`); local filesystem for input files (`/data/input/`) and output files (`/data/output/`)  
**Testing**: JUnit 5, Spring Boot Test, Testcontainers (PostgreSQL), MockMvc; Jest, React Testing Library  
**Target Platform**: Linux/macOS localhost via Docker Compose; desktop browsers (Chrome/Firefox/Edge, latest)  
**Project Type**: Web application — three-microservice backend + React SPA frontend  
**Performance Goals**: Prototype-grade — file import of 1,000 records under 5 seconds; UI response < 2s with no concurrency  
**Constraints**: Strictly localhost; no authentication/identity in scope; local file paths pre-configured at deploy time; prototype reliability SLAs only  
**Scale/Scope**: Single operator at a time; sample files up to ~5,000 records; three CSV profile mappings fixed at deploy time

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| # | Principle | Status | Notes |
|---|-----------|--------|-------|
| I | **Service Independence** | ⚠️ JUSTIFIED | Services are independently deployable and testable. Frontend-to-service communication uses REST/JSON, while cross-service domain reads use the documented shared PostgreSQL schema as a prototype-only tradeoff. |
| II | **API-First Design** | ✅ PASS | OpenAPI-style contracts defined in `contracts/` before implementation; all endpoints versioned under `/api/v1/` |
| III | **Test-First (NON-NEGOTIABLE)** | ✅ PASS | Integration tests required for all DB operations (Testcontainers) and REST endpoints (MockMvc); TDD workflow enforced |
| IV | **Database Isolation** | ⚠️ JUSTIFIED | Shared PostgreSQL schema `public` used for prototype (permitted by constitution §IV when documented); see Complexity Tracking |
| V | **Observability & Reliability** | ✅ PASS | Structured JSON logging (Logback), trace IDs on all requests, `/actuator/health` on every service, React error boundaries, graceful degradation |

**Gate result**: PASS with two documented and justified prototype deviations (Principles I and IV — shared-schema coordination).

**Post-Phase-1 re-check**: All five gates remain PASS. Shared-schema coordination and database-isolation deviations are documented and justified. No new violations introduced by Phase 1 design.

## Project Structure

### Documentation (this feature)

```text
specs/001-payment-billing-prototype/
├── plan.md              # This file (/speckit.plan output)
├── research.md          # Phase 0 research (format decisions, matching algorithm, edge cases)
├── data-model.md        # Phase 1 data model (all tables, ERD, Flyway convention)
├── quickstart.md        # Phase 1 runbook (Docker Compose, input file placement, health checks)
├── contracts/
│   ├── import-service.md    # REST contract: file list, file details, trigger import, get payment, logs
│   ├── matching-service.md  # REST contract: billing account CRUD, run matching, get match result
│   └── handoff-service.md   # REST contract: request handoff, get status, list output files
└── tasks.md             # Phase 2 output (/speckit.tasks — NOT created by /speckit.plan)
```

### Source Code (repository root)

```text
services/
├── import-service/              # Spring Boot, port 8001
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/prototype/importservice/
│   │   │   │   ├── api/         # FilesController, ImportController, PaymentsController, LogsController
│   │   │   │   ├── domain/      # JPA entities (InputFile, ImportedPayment), Spring Data repositories
│   │   │   │   ├── service/     # ImportService, FileDiscoveryService
│   │   │   │   ├── format/      # InputProfileType enum, BankplCsvParser, PaypalCsvParser,
│   │   │   │   │                #   CustcanCsvParser, PaymentConverter
│   │   │   │   └── config/      # FormatProfileConfig (folder→format mapping), CorsConfig
│   │   │   └── resources/
│   │   │       ├── application.yml
│   │   │       └── db/migration/
│   │   │           └── V1__import_init.sql   # Creates input_files, imported_payments, application_logs
│   │   └── test/java/com/prototype/importservice/
│   │       ├── api/             # MockMvc controller tests
│   │       ├── service/         # Service unit tests
│   │       ├── format/          # Parser and converter unit tests
│   │       └── integration/     # Testcontainers DB integration tests
│   └── pom.xml
│
├── matching-service/            # Spring Boot, port 8002
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/prototype/matchingservice/
│   │   │   │   ├── api/         # BillingAccountController, MatchingController
│   │   │   │   ├── domain/      # JPA entities (BillingAccount, PaymentMatchResult), repositories
│   │   │   │   ├── service/     # BillingAccountService, MatchingService, MatchingEngine
│   │   │   │   └── config/      # CorsConfig, RetryConfig
│   │   │   └── resources/
│   │   │       ├── application.yml
│   │   │       └── db/migration/
│   │   │           └── V2__matching_init.sql  # Creates billing_accounts, payment_match_results
│   │   └── test/java/com/prototype/matchingservice/
│   │       ├── api/
│   │       ├── service/
│   │       └── integration/
│   └── pom.xml
│
└── handoff-service/             # Spring Boot, port 8003
    ├── src/
    │   ├── main/
    │   │   ├── java/com/prototype/handoffservice/
    │   │   │   ├── api/         # HandoffController, OutputFilesController, EligibilityController
    │   │   │   ├── domain/      # JPA entities (HandoffRequest, OutputFile), repositories
    │   │   │   ├── service/     # HandoffService, EligibilityChecker, OutputFileGenerator
    │   │   │   └── config/      # CorsConfig, OutputPathConfig
    │   │   └── resources/
    │   │       ├── application.yml
    │   │       └── db/migration/
    │   │           └── V3__handoff_init.sql   # Creates handoff_requests, output_files
    │   └── test/java/com/prototype/handoffservice/
    │       ├── api/
    │       ├── service/
    │       └── integration/
    └── pom.xml

frontend/                        # React 18 + TypeScript, Vite 5, port 3000
├── src/
│   ├── components/              # Shared: NavBar, ErrorBoundary, StatusBadge, DataTable, Modal
│   ├── pages/
│   │   ├── HomePage.tsx
│   │   ├── FilesListPage.tsx
│   │   ├── FileDetailsPage.tsx
│   │   ├── PaymentDetailsPage.tsx
│   │   ├── BillingAccountsPage.tsx
│   │   └── LogsPage.tsx
│   ├── services/                # importApi.ts, matchingApi.ts, handoffApi.ts (Axios clients)
│   ├── types/                   # Shared TypeScript interfaces matching API response shapes
│   └── main.tsx
├── package.json
├── vite.config.ts
└── tsconfig.json

data/                            # Local file storage (Docker Compose volume mount)
├── input/
│   ├── bankpl/                  # BANKPL CSV profile
│   ├── paypal/                  # PAYPAL CSV profile
│   └── custcan/                 # CUSTCAN CSV profile
└── output/                      # Handoff output files generated by handoff-service

docker-compose.yml               # Orchestrates postgres + 3 services + frontend
.env.example                     # Environment variable template (no secrets committed)
```

**Structure Decision**: Option 2 (Web application) — three separate microservice modules under `services/`, one React SPA under `frontend/`, shared data volume under `data/`. Each service has its own `pom.xml` and Flyway migrations targeting the shared PostgreSQL schema. Docker Compose at repository root orchestrates the full stack.

## Complexity Tracking

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|--------------------------------------|
| Shared PostgreSQL schema (all three services read/write the same `public` schema) | Eliminates cross-service HTTP calls for read-only cross-domain queries (e.g., handoff-service checking payment validation status and match status before writing a handoff record) | Per-service schema isolation would require REST federation endpoints for every cross-domain read — at minimum 2–3 additional endpoints and retry logic per handoff eligibility check. Excessive overhead for a prototype with one operator and no concurrency requirement. Constitution §IV explicitly permits this exception for prototypes when documented. |

Table ownership remains strict within the shared schema: each table has a single owning service, while cross-service access is limited to documented read-only queries where explicitly stated.


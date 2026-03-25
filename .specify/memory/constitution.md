<!--
Sync Impact Report
- Version change: 1.0.0 -> 1.0.1
- Modified principles:
	- I. Service Independence (clarified prototype shared-schema exception)
- Added sections:
	- None
- Removed sections:
	- None
- Templates requiring updates:
	- ✅ No template changes required; current templates consume constitution generically
- Follow-up TODOs:
	- None
-->

# Microservices Application Constitution

## Core Principles

### I. Service Independence
Each microservice must be independently deployable, testable, and scalable. Frontend-to-service communication uses versioned REST APIs (JSON). In production-oriented designs, inter-service communication should use versioned REST APIs. In this prototype, documented read-only cross-service coordination through a shared PostgreSQL schema is permitted when it reduces implementation overhead and does not require shared business-logic libraries. No shared libraries between services except common DTOs and schemas.

### II. API-First Design
Every service exposes REST endpoints with clear contracts (OpenAPI/Swagger). Request/response in JSON format. All service-to-service communication must be documented and versioned. Breaking changes require major version increment.

### III. Test-First (NON-NEGOTIABLE)
Integration tests required for: database operations, inter-service REST calls, repository patterns. TDD workflow: tests written → approved → fail → implement.

### IV. Database Isolation
Preferred model is per-service PostgreSQL schema ownership, but shared schema between multiple microservices is allowed in this prototype when it reduces implementation overhead. Any shared schema usage must be explicitly documented, read/write ownership must be defined per table, and migrations must remain backward compatible.

### V. Observability & Reliability
Structured logging (JSON format) with request tracing IDs. All services log to stdout. Frontend error boundaries required. Graceful degradation when services unavailable. Health check endpoint on every service (/actuator/health for Spring).

## Technology Stack

- **Backend**: Java 21+, Spring Boot 3.x, Spring Data JPA, Spring Web
- **Database**: PostgreSQL 14+ (separate schema preferred; shared schema allowed for prototype)
- **Frontend**: React 18+, TypeScript, Axios/Fetch for API calls
- **API Communication**: REST + JSON, lightweight connection pool suitable for prototype load
- **Running Environment**: localhost development, Docker Compose for local orchestration
- **Build Tools**: Maven (Java), npm/pnpm (React)

## Microservices Architecture

### Service Organization
- Microservice boundaries are intentionally flexible at prototype stage.
- Final service set is TBD and will be defined after initial domain discovery.
- Authentication and user login are intentionally out of scope for this prototype.
- API Gateway remains optional for local routing on localhost.

### Communication Layer
- If inter-service HTTP calls are introduced, they must include retry logic (max 3 retries, 1s backoff)
- Request timeouts: 5s for inter-service, 30s for frontend
- CORS enabled only for localhost:3000 (React frontend) on backend ports

### Deployment Structure
```
localhost:8001 - Service A (Port)
localhost:8002 - Service B (Port)
localhost:3000 - React Frontend
localhost:5432 - PostgreSQL (or containerized)
```

## Governance
Constitution supersedes all individual service decisions.

Amendment procedure:
- Any principle or governance change must be documented in this file.
- Ratification date remains the original adoption date.
- Last amended date must be updated on every accepted change.
- Versioning follows semantic versioning for governance changes:
	- MAJOR: incompatible principle removals or redefinitions
	- MINOR: new principle or materially expanded governance requirements
	- PATCH: clarifications, wording fixes, and non-semantic refinements

Compliance review expectations for all PRs and planning outputs:
- API contract compliance (version-safe)
- Database strategy compliance (per-service schema preferred, shared schema allowed when documented)
- Shared-schema ownership compliance (single owning service per table; cross-service reads documented; no cross-service writes)
- Runtime scope compliance (localhost prototype, no authentication/login unless constitution is amended)
- Security: no credentials in code, env vars for sensitive config

**Version**: 1.0.1 | **Ratified**: 2026-03-25 | **Last Amended**: 2026-03-25

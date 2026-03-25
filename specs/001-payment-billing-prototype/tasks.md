# Tasks: Payment Import and Billing Handoff Prototype

**Input**: Design documents from `/specs/001-payment-billing-prototype/`  
**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/

**Tests**: Integration, contract, and frontend tests are included because the constitution requires test-first delivery for backend flows and API behavior.

**Organization**: Tasks are grouped by user story so each story can be implemented and validated as an increment.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no blocking dependency on unfinished tasks)
- **[Story]**: Which user story this task belongs to (`[US1]`, `[US2]`, `[US3]`, `[US4]`)
- Every task includes exact file paths

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Create the project skeleton, local orchestration, and baseline build configuration.

- [x] T001 Create repository structure and initial module manifests in `services/import-service/pom.xml`, `services/matching-service/pom.xml`, `services/handoff-service/pom.xml`, and `frontend/package.json`
- [x] T002 [P] Configure local orchestration and environment templates in `docker-compose.yml` and `.env.example`
- [x] T003 [P] Create Spring Boot entrypoints in `services/import-service/src/main/java/com/prototype/importservice/ImportServiceApplication.java`, `services/matching-service/src/main/java/com/prototype/matchingservice/MatchingServiceApplication.java`, and `services/handoff-service/src/main/java/com/prototype/handoffservice/HandoffServiceApplication.java`
- [x] T004 [P] Initialize React and TypeScript toolchain in `frontend/vite.config.ts`, `frontend/tsconfig.json`, `frontend/src/main.tsx`, and `frontend/src/App.tsx`

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Establish the database, service configuration, logging, routing shell, and test harness required by all stories.

**⚠️ CRITICAL**: No user story work should begin until this phase is complete.

- [x] T005 Create import-service schema migration in `services/import-service/src/main/resources/db/migration/V1__import_init.sql`
- [x] T006 [P] Create matching-service schema migration in `services/matching-service/src/main/resources/db/migration/V2__matching_init.sql`
- [x] T007 [P] Create handoff-service schema migration in `services/handoff-service/src/main/resources/db/migration/V3__handoff_init.sql`
- [x] T008 Configure shared service settings in `services/import-service/src/main/resources/application.yml`, `services/matching-service/src/main/resources/application.yml`, and `services/handoff-service/src/main/resources/application.yml`
- [x] T009 [P] Implement trace ID, structured logging, and CORS configuration in `services/import-service/src/main/java/com/prototype/importservice/config/`, `services/matching-service/src/main/java/com/prototype/matchingservice/config/`, and `services/handoff-service/src/main/java/com/prototype/handoffservice/config/`
- [x] T009A [P] Configure Spring Boot Actuator health endpoints in `services/import-service/src/main/resources/application.yml`, `services/matching-service/src/main/resources/application.yml`, and `services/handoff-service/src/main/resources/application.yml`
- [x] T010 [P] Establish backend test harness with Testcontainers and MockMvc in `services/import-service/src/test/java/`, `services/matching-service/src/test/java/`, and `services/handoff-service/src/test/java/`
- [x] T010A [P] Add health endpoint integration tests in `services/import-service/src/test/java/com/prototype/importservice/integration/`, `services/matching-service/src/test/java/com/prototype/matchingservice/integration/`, and `services/handoff-service/src/test/java/com/prototype/handoffservice/integration/`
- [x] T011 Create shared frontend shell and navigation in `frontend/src/components/NavBar.tsx`, `frontend/src/components/ErrorBoundary.tsx`, `frontend/src/components/StatusBadge.tsx`, `frontend/src/components/DataTable.tsx`, and `frontend/src/App.tsx`
- [x] T012 [P] Create shared frontend API clients and domain types in `frontend/src/services/importApi.ts`, `frontend/src/services/matchingApi.ts`, `frontend/src/services/handoffApi.ts`, `frontend/src/types/import.ts`, `frontend/src/types/matching.ts`, and `frontend/src/types/handoff.ts`

**Checkpoint**: Foundation ready. User story work can now start.

---

## Phase 3: User Story 1 - Import and Review Payment Files (Priority: P1) 🎯 MVP

**Goal**: Let an operator discover local CSV files, import them according to BANKPL/PAYPAL/CUSTCAN profiles, and inspect file-level and payment-level import results.

**Independent Test**: Place sample files in `data/input/bankpl/`, `data/input/paypal/`, and `data/input/custcan/`, trigger import from the UI, and verify file details plus imported payment rows in the database.

### Tests for User Story 1

- [x] T013 [P] [US1] Add import-service contract tests for file listing, file details, import trigger, and payment details in `services/import-service/src/test/java/com/prototype/importservice/api/FilesControllerContractTest.java` and `services/import-service/src/test/java/com/prototype/importservice/api/PaymentsControllerContractTest.java`
- [x] T014 [P] [US1] Add import-service integration tests for BANKPL, PAYPAL, and CUSTCAN import flows in `services/import-service/src/test/java/com/prototype/importservice/integration/ImportServiceIntegrationTest.java`
- [x] T015 [P] [US1] Add frontend tests for file browsing and import results in `frontend/src/pages/__tests__/FilesListPage.test.tsx` and `frontend/src/pages/__tests__/FileDetailsPage.test.tsx`

### Implementation for User Story 1

- [x] T016 [P] [US1] Create import domain entities and repositories in `services/import-service/src/main/java/com/prototype/importservice/domain/InputFile.java`, `services/import-service/src/main/java/com/prototype/importservice/domain/ImportedPayment.java`, `services/import-service/src/main/java/com/prototype/importservice/domain/InputFileRepository.java`, and `services/import-service/src/main/java/com/prototype/importservice/domain/ImportedPaymentRepository.java`
- [x] T017 [P] [US1] Implement CSV profile parsing and conversion in `services/import-service/src/main/java/com/prototype/importservice/format/InputProfileType.java`, `services/import-service/src/main/java/com/prototype/importservice/format/BankplCsvParser.java`, `services/import-service/src/main/java/com/prototype/importservice/format/PaypalCsvParser.java`, `services/import-service/src/main/java/com/prototype/importservice/format/CustcanCsvParser.java`, and `services/import-service/src/main/java/com/prototype/importservice/format/PaymentConverter.java`
- [x] T018 [US1] Implement file discovery and profile detection in `services/import-service/src/main/java/com/prototype/importservice/config/FormatProfileConfig.java` and `services/import-service/src/main/java/com/prototype/importservice/service/FileDiscoveryService.java`
- [x] T019 [US1] Implement import orchestration, validation, and partial-success persistence in `services/import-service/src/main/java/com/prototype/importservice/service/ImportService.java` and `services/import-service/src/main/java/com/prototype/importservice/service/PaymentValidationService.java`
- [x] T019A [US1] Enforce duplicate-import rejection and preserve existing imported records in `services/import-service/src/main/java/com/prototype/importservice/service/ImportService.java`
- [x] T020 [US1] Implement import REST endpoints in `services/import-service/src/main/java/com/prototype/importservice/api/FilesController.java`, `services/import-service/src/main/java/com/prototype/importservice/api/ImportController.java`, and `services/import-service/src/main/java/com/prototype/importservice/api/PaymentsController.java`
- [x] T021 [US1] Implement files list and file details pages in `frontend/src/pages/FilesListPage.tsx` and `frontend/src/pages/FileDetailsPage.tsx`
- [x] T022 [US1] Connect frontend import workflows and DTO mapping in `frontend/src/services/importApi.ts` and `frontend/src/types/import.ts`

**Checkpoint**: User Story 1 should be fully functional and independently demonstrable.

---

## Phase 4: User Story 2 - Match Payments to Billing Accounts (Priority: P2)

**Goal**: Let an operator manage billing accounts and run profile-aware payment matching using account identifier, IBAN, and tax identifier rules.

**Independent Test**: Create billing accounts, run matching, and verify `MATCHED`, `UNMATCHED`, and `AMBIGUOUS` results for imported payments.

### Tests for User Story 2

- [x] T023 [P] [US2] Add matching-service contract tests for billing account CRUD and match result endpoints in `services/matching-service/src/test/java/com/prototype/matchingservice/api/BillingAccountControllerContractTest.java` and `services/matching-service/src/test/java/com/prototype/matchingservice/api/MatchingControllerContractTest.java`
- [x] T024 [P] [US2] Add matching-service integration tests for BANKPL, PAYPAL, and CUSTCAN matching rules, including ordinary `AMBIGUOUS` outcomes when more than one billing account satisfies the configured matching conditions, in `services/matching-service/src/test/java/com/prototype/matchingservice/integration/MatchingServiceIntegrationTest.java`
- [x] T025 [P] [US2] Add frontend tests for billing account management and match-status rendering in `frontend/src/pages/__tests__/BillingAccountsPage.test.tsx` and `frontend/src/pages/__tests__/FileDetailsMatchStatus.test.tsx`

### Implementation for User Story 2

- [x] T026 [P] [US2] Create matching domain entities and repositories in `services/matching-service/src/main/java/com/prototype/matchingservice/domain/BillingAccount.java`, `services/matching-service/src/main/java/com/prototype/matchingservice/domain/PaymentMatchResult.java`, `services/matching-service/src/main/java/com/prototype/matchingservice/domain/BillingAccountRepository.java`, and `services/matching-service/src/main/java/com/prototype/matchingservice/domain/PaymentMatchResultRepository.java`
- [x] T027 [US2] Implement profile-aware matching logic, including ordinary `AMBIGUOUS` outcomes when more than one billing account satisfies the configured matching conditions, in `services/matching-service/src/main/java/com/prototype/matchingservice/service/MatchingEngine.java`
- [x] T028 [US2] Implement billing account CRUD and matching orchestration in `services/matching-service/src/main/java/com/prototype/matchingservice/service/BillingAccountService.java` and `services/matching-service/src/main/java/com/prototype/matchingservice/service/MatchingService.java`
- [x] T029 [US2] Implement billing account and matching REST endpoints in `services/matching-service/src/main/java/com/prototype/matchingservice/api/BillingAccountController.java` and `services/matching-service/src/main/java/com/prototype/matchingservice/api/MatchingController.java`
- [x] T030 [US2] Implement billing account UI and matching actions in `frontend/src/pages/BillingAccountsPage.tsx`, `frontend/src/services/matchingApi.ts`, and `frontend/src/types/matching.ts`

**Checkpoint**: User Stories 1 and 2 should both work, and matching should be re-runnable without losing traceability.

---

## Phase 5: User Story 3 - Hand Off Selected Payment to Billing (Priority: P3)

**Goal**: Let an operator request handoff for an eligible payment and generate a local output JSON file with billing-ready data.

**Independent Test**: Select a matched and valid payment, request handoff, verify output file creation in `data/output/`, and confirm duplicate/ineligible requests are rejected with explicit reasons.

### Tests for User Story 3

- [x] T031 [P] [US3] Add handoff-service contract tests for handoff, eligibility, and output file endpoints in `services/handoff-service/src/test/java/com/prototype/handoffservice/api/HandoffControllerContractTest.java` and `services/handoff-service/src/test/java/com/prototype/handoffservice/api/OutputFilesControllerContractTest.java`
- [x] T032 [P] [US3] Add handoff-service integration tests for eligibility rules, duplicate handoff prevention, and output file generation in `services/handoff-service/src/test/java/com/prototype/handoffservice/integration/HandoffServiceIntegrationTest.java`
- [x] T033 [P] [US3] Add frontend tests for payment handoff actions and status feedback in `frontend/src/pages/__tests__/PaymentDetailsPage.test.tsx`
- [x] T033A [P] [US3] Add frontend tests for payment details rendering of validation results, match reason, and handoff history in `frontend/src/pages/__tests__/PaymentDetailsPage.test.tsx`

### Implementation for User Story 3

- [x] T034 [P] [US3] Create handoff domain entities and repositories in `services/handoff-service/src/main/java/com/prototype/handoffservice/domain/HandoffRequest.java`, `services/handoff-service/src/main/java/com/prototype/handoffservice/domain/OutputFile.java`, `services/handoff-service/src/main/java/com/prototype/handoffservice/domain/HandoffRequestRepository.java`, and `services/handoff-service/src/main/java/com/prototype/handoffservice/domain/OutputFileRepository.java`
- [x] T035 [US3] Implement eligibility evaluation and audit persistence in `services/handoff-service/src/main/java/com/prototype/handoffservice/service/EligibilityChecker.java` and `services/handoff-service/src/main/java/com/prototype/handoffservice/service/HandoffService.java`
- [x] T035A [US3] Persist repeated ineligible handoff attempts with `SKIPPED` execution status and no new output file in `services/handoff-service/src/main/java/com/prototype/handoffservice/service/HandoffService.java`
- [x] T036 [US3] Implement output file generation in `services/handoff-service/src/main/java/com/prototype/handoffservice/service/OutputFileGenerator.java` and `services/handoff-service/src/main/java/com/prototype/handoffservice/config/OutputPathConfig.java`
- [x] T037 [US3] Implement handoff REST endpoints in `services/handoff-service/src/main/java/com/prototype/handoffservice/api/HandoffController.java`, `services/handoff-service/src/main/java/com/prototype/handoffservice/api/OutputFilesController.java`, and `services/handoff-service/src/main/java/com/prototype/handoffservice/api/EligibilityController.java`
- [x] T038 [US3] Implement payment detail handoff workflow in `frontend/src/pages/PaymentDetailsPage.tsx`, `frontend/src/services/handoffApi.ts`, and `frontend/src/types/handoff.ts`
- [x] T038A [US3] Implement payment details data loading and rendering for validation results, match outcome reason, and handoff history in `frontend/src/pages/PaymentDetailsPage.tsx`, `frontend/src/services/importApi.ts`, `frontend/src/services/matchingApi.ts`, `frontend/src/services/handoffApi.ts`, and related `frontend/src/types/`

**Checkpoint**: User Stories 1, 2, and 3 should support the complete business flow from file import to billing handoff.

---

## Phase 6: User Story 4 - Monitor Processing and Diagnose Issues (Priority: P3)

**Goal**: Let an operator inspect application logs and process history from the web UI.

**Independent Test**: Execute import, matching, and handoff operations, then open the logs page and verify ordered events, outcomes, and traceable references.

### Tests for User Story 4

- [x] T039 [US4] Add contract tests for logs query parameters and response shape in `services/import-service/src/test/java/com/prototype/importservice/api/LogsControllerContractTest.java`
- [x] T040 [P] [US4] Add controller tests for log retrieval in `services/import-service/src/test/java/com/prototype/importservice/api/LogsControllerContractTest.java`
- [x] T041 [P] [US4] Add integration tests for application log retrieval and filtering in `services/import-service/src/test/java/com/prototype/importservice/integration/ApplicationLogsIntegrationTest.java`
- [x] T042 [P] [US4] Add frontend tests for log browsing in `frontend/src/pages/__tests__/LogsPage.test.tsx`

### Implementation for User Story 4

- [x] T043 [US4] Implement application log query service and endpoint in `services/import-service/src/main/java/com/prototype/importservice/service/ApplicationLogQueryService.java` and `services/import-service/src/main/java/com/prototype/importservice/api/LogsController.java`
- [x] T044 [US4] Implement logs page and filters in `frontend/src/pages/LogsPage.tsx` and `frontend/src/services/importApi.ts`
- [x] T045 [US4] Implement dashboard-style navigation summaries in `frontend/src/pages/HomePage.tsx`

**Checkpoint**: All user stories should now be functional, and operators should be able to inspect logs for every major workflow.

---

## Phase 7: Polish & Cross-Cutting Concerns

**Purpose**: Final hardening, documentation, and cross-story quality improvements.

- [x] T046 [P] Add parser, normalization, and output generation unit tests in `services/import-service/src/test/java/com/prototype/importservice/format/`, `services/matching-service/src/test/java/com/prototype/matchingservice/service/`, and `services/handoff-service/src/test/java/com/prototype/handoffservice/service/`
- [x] T047 [P] Polish responsive theme and accessibility across `frontend/src/components/`, `frontend/src/pages/`, and `frontend/src/index.css`
- [x] T048 Update runbook and sample data guidance in `specs/001-payment-billing-prototype/quickstart.md`
- [x] T049 Run end-to-end quickstart validation against `docker-compose.yml` and `specs/001-payment-billing-prototype/quickstart.md`
- [x] T049A Add end-to-end traceability validation from source file to imported payment, match result, handoff attempt, output file, and logs in `specs/001-payment-billing-prototype/quickstart.md` and supporting integration test coverage under `services/*/src/test/java/`

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies, can start immediately.
- **Foundational (Phase 2)**: Depends on Setup and blocks all user stories.
- **User Story 1 (Phase 3)**: Depends on Foundational only.
- **User Story 2 (Phase 4)**: Depends on Foundational and imported payment data from User Story 1.
- **User Story 3 (Phase 5)**: Depends on Foundational, User Story 1, and User Story 2.
- **User Story 4 (Phase 6)**: Depends on Foundational; gains the most value after User Stories 1 to 3 are available.
- **Polish (Phase 7)**: Depends on completion of the desired user stories.

### User Story Dependencies

- **US1**: First MVP slice, no dependency on later stories.
- **US2**: Requires imported payments created by US1.
- **US3**: Requires valid imported payments from US1 and successful matching from US2.
- **US4**: Can be implemented after Foundational, but should be validated with event data produced by US1 to US3.

### Within Each User Story

- Contract and integration tests are written before core implementation.
- Entities and repositories come before service logic.
- Services come before REST endpoints.
- Backend implementation comes before frontend integration for the same story.

### Parallel Opportunities

- Setup tasks marked `[P]` can run in parallel.
- Flyway migrations in Phase 2 can be created in parallel.
- Frontend shared shell and API client work can proceed in parallel after service configuration is in place.
- Within each story, tests marked `[P]` can be written in parallel.
- Story-specific entities/parsers can be developed in parallel where they touch different files.

---

## Parallel Example: User Story 1

```bash
Task: "Add import-service contract tests in services/import-service/src/test/java/com/prototype/importservice/api/FilesControllerContractTest.java and services/import-service/src/test/java/com/prototype/importservice/api/PaymentsControllerContractTest.java"
Task: "Add import-service integration tests in services/import-service/src/test/java/com/prototype/importservice/integration/ImportServiceIntegrationTest.java"
Task: "Add frontend tests in frontend/src/pages/__tests__/FilesListPage.test.tsx and frontend/src/pages/__tests__/FileDetailsPage.test.tsx"

Task: "Create import domain entities and repositories in services/import-service/src/main/java/com/prototype/importservice/domain/"
Task: "Implement CSV profile parsing and conversion in services/import-service/src/main/java/com/prototype/importservice/format/"
```

## Parallel Example: User Story 2

```bash
Task: "Add matching-service contract tests in services/matching-service/src/test/java/com/prototype/matchingservice/api/"
Task: "Add matching-service integration tests in services/matching-service/src/test/java/com/prototype/matchingservice/integration/MatchingServiceIntegrationTest.java"
Task: "Add frontend tests in frontend/src/pages/__tests__/BillingAccountsPage.test.tsx and frontend/src/pages/__tests__/FileDetailsMatchStatus.test.tsx"

Task: "Create matching domain entities and repositories in services/matching-service/src/main/java/com/prototype/matchingservice/domain/"
Task: "Implement billing account UI in frontend/src/pages/BillingAccountsPage.tsx"
```

## Parallel Example: User Story 3

```bash
Task: "Add handoff-service contract tests in services/handoff-service/src/test/java/com/prototype/handoffservice/api/"
Task: "Add handoff-service integration tests in services/handoff-service/src/test/java/com/prototype/handoffservice/integration/HandoffServiceIntegrationTest.java"
Task: "Add frontend tests in frontend/src/pages/__tests__/PaymentDetailsPage.test.tsx"

Task: "Create handoff domain entities and repositories in services/handoff-service/src/main/java/com/prototype/handoffservice/domain/"
Task: "Implement output file generation in services/handoff-service/src/main/java/com/prototype/handoffservice/service/OutputFileGenerator.java"
```

## Parallel Example: User Story 4

```bash
Task: "Add logs contract tests in services/import-service/src/test/java/com/prototype/importservice/api/LogsControllerContractTest.java"
Task: "Add backend log integration tests in services/import-service/src/test/java/com/prototype/importservice/integration/ApplicationLogsIntegrationTest.java"
Task: "Add frontend tests in frontend/src/pages/__tests__/LogsPage.test.tsx"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 1: Setup.
2. Complete Phase 2: Foundational.
3. Complete Phase 3: User Story 1.
4. Validate import, file details, and payment persistence end-to-end.

### Incremental Delivery

1. Deliver US1 as the MVP for file import and review.
2. Add US2 to enable billing account maintenance and payment matching.
3. Add US3 to enable billing handoff and local output generation.
4. Add US4 to expose logs and operational visibility.
5. Finish with Phase 7 polish and full quickstart validation.

### Parallel Team Strategy

1. Team completes Setup and Foundational phases together.
2. After Foundational is complete:
   - Developer A focuses on import-service and US1 frontend pages.
   - Developer B focuses on matching-service and billing account UI.
   - Developer C focuses on handoff-service and payment detail UX.
3. US4 can be developed once logging infrastructure and at least one backend workflow are in place.

---

## Notes

- `[P]` tasks operate on separate files and can be parallelized safely.
- `[US1]` through `[US4]` labels preserve traceability from tasks to user stories.
- All tasks use English file names and descriptions as requested.
- The generated tasks assume the current design artifacts remain the source of truth for implementation.
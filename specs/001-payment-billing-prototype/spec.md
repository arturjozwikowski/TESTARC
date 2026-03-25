# Feature Specification: Payment Import and Billing Handoff Prototype

**Feature Branch**: `001-payment-billing-prototype`  
**Created**: 2026-03-25  
**Status**: Draft  
**Input**: User description: "Prototype web application for loading payments from files, validating and matching them to billing accounts, and handing selected payments off to a billing system"

## Clarifications

### Session 2026-03-25

- Q: Should `AMBIGUOUS` matching be treated as a normal business outcome or only as an exceptional data-integrity case? → A: `AMBIGUOUS` is a normal business outcome for matching and may occur during ordinary operation.
- Q: How can ordinary `AMBIGUOUS` occur if billing accounts keep unique identifiers? → A: The matching design must allow additional current or future matching algorithms beyond unique identifier equality, and these algorithms may yield more than one valid billing-account candidate for a payment.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Import and review payment files (Priority: P1)

As an operator, I want to browse local payment files, review their details, and load them into the database so that payment processing can begin.

**Why this priority**: Import is the entry point for all downstream processing and business value.

**Independent Test**: Can be independently tested by placing supported sample files in configured local folders, loading one file, and confirming records are visible in file details and stored in the database.

**Acceptance Scenarios**:

1. **Given** a payment file is located in a configured source folder, **When** the operator starts import, **Then** the system determines one of three supported CSV input profiles from the folder path, converts the profile-specific column set to the internal structure, and stores valid payments in the database.
2. **Given** a file contains both valid and invalid records, **When** import finishes, **Then** valid records are loaded, invalid records are rejected, and each rejected record includes a clear reason.
3. **Given** a file was already imported successfully, **When** the operator starts import again for the same file, **Then** the system rejects the request, preserves existing imported records, and shows a clear duplicate-import explanation.

---

### User Story 2 - Match payments to billing accounts (Priority: P2)

As an operator, I want to manage billing accounts and run payment-to-account verification so that each payment can be linked to the correct billing account.

**Why this priority**: Account matching is required before a payment can be handed off.

**Independent Test**: Can be independently tested by updating billing accounts, running verification, and checking match status changes for affected payments.

**Acceptance Scenarios**:

1. **Given** imported payments and billing accounts exist, **When** verification is executed, **Then** each payment is marked as matched, unmatched, or ambiguous with an explicit reason.
2. **Given** billing account data is modified, **When** verification is re-run, **Then** match outcomes are recalculated and updated for impacted payments.

---

### User Story 3 - Hand off selected payment to billing (Priority: P3)

As an operator, I want to open payment details and request handoff to billing so that the system can generate the required output file for business processing.

**Why this priority**: This is the final business step of the prototype and depends on successful import and matching.

**Independent Test**: Can be independently tested by selecting an eligible payment and confirming that a dedicated local output file is generated and linked to that payment.

**Acceptance Scenarios**:

1. **Given** a payment meets handoff eligibility rules, **When** the operator clicks the handoff action in payment details, **Then** the system generates a dedicated local output file and marks the payment as handed off.
2. **Given** a payment does not meet eligibility rules, **When** the operator tries to hand it off, **Then** the system blocks the action and shows a clear explanation.
3. **Given** a payment was already handed off successfully, **When** the operator requests handoff again, **Then** the system records the repeated attempt for audit purposes, does not generate a new output file, and shows a clear explanation.

---

### User Story 4 - Monitor processing and diagnose issues (Priority: P3)

As an operator, I want to review application logs and processing history so that I can confirm outcomes and quickly diagnose errors.

**Why this priority**: Operational visibility improves reliability of prototype testing and support.

**Independent Test**: Can be independently tested by executing import, matching, and handoff actions and confirming that all events appear in logs with useful context.

**Acceptance Scenarios**:

1. **Given** business actions were executed, **When** the operator opens the logs page, **Then** the system shows ordered events including event type, timestamp, and outcome.

### Edge Cases

- The same input file is selected for import more than once.
- A file is empty or contains only headers.
- A file path does not map to any of the three configured CSV input profiles.
- File content does not match the column set expected for its folder path profile.
- A file contains a mixture of valid and invalid records.
- Billing account list is empty when verification is run.
- A single payment satisfies matching conditions for more than one billing account.
- A payment handoff is requested multiple times.
- Local output directory is temporarily unavailable or has no free space.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: System MUST provide a page listing locally available input files for payment import.
- **FR-002**: System MUST provide file details showing payments found in a file and import outcomes for each payment.
- **FR-003**: System MUST support exactly three CSV-based input payment profiles for import: BANKPL, PAYPAL, and CUSTCAN.
- **FR-004**: System MUST determine which CSV profile rules to apply based on the local directory path of the selected input file.
- **FR-005**: System MUST convert payment data from the detected CSV profile column set into the database target structure before validation and persistence.
- **FR-006**: System MUST allow an operator to trigger loading of payments from a selected local file into the database.
- **FR-006A**: System MUST reject a repeated import attempt for the same local input file if that file was already imported successfully, and MUST show a clear duplicate-import explanation without creating duplicate payment records.
- **FR-007**: System MUST validate imported payment records and store validation outcomes per record.
- **FR-008**: System MUST provide a page for creating, updating, viewing, and removing billing account records.
- **FR-009**: System MUST evaluate relationships between stored payments and billing account records and persist match status for each payment.
- **FR-009A**: System MUST persist one of three match outcomes for each evaluated payment: MATCHED, UNMATCHED, or AMBIGUOUS, with an explicit reason for the assigned outcome, including outcomes produced by additional configured matching algorithms beyond unique identifier equality.
- **FR-010**: System MUST provide payment detail view with current status, validation results, account match information, and handoff history.
- **FR-011**: System MUST allow an operator to request handoff of a selected eligible payment from payment detail view.
- **FR-012**: System MUST generate a dedicated local output file containing selected payment data when handoff is requested.
- **FR-013**: System MUST prevent handoff request for payments that do not meet eligibility rules and explain the reason.
- **FR-013A**: System MUST record every handoff attempt for audit purposes, including repeated and ineligible attempts, while preventing creation of more than one successful output file for the same payment.
- **FR-014**: System MUST provide an application logs page showing import, conversion, validation, matching, and handoff events.
- **FR-015**: System MUST retain all input and output files on local storage and make them traceable to related records in the system.
- **FR-015A**: System MUST maintain traceability across shared-database service boundaries so that each imported payment can be linked to its source file, current match result, handoff attempts, and generated output files.
- **FR-016**: System MUST provide a home page with navigation menu to all key pages: home, billing accounts, files list, file details, payment details, and logs.
- **FR-017**: System MUST use a visual style primarily based on orange, black, white, and gray colors while preserving readability.
- **FR-018**: System MUST support partial-success processing, where valid records are processed and invalid records are reported without aborting the full batch.

### Key Entities *(include if feature involves data)*

- **Input File**: Local source CSV file prepared for import, with attributes such as file name, directory path, detected profile type, import status, and import timestamp.
- **Input Format Profile**: One of three supported CSV parsing and conversion rule sets selected from file directory path: BANKPL, PAYPAL, or CUSTCAN.
- **Imported Payment**: Single payment record loaded from input file, with source-profile-specific identifiers, payer data, amount, optional currency, payment date, validation status, and lifecycle status.
- **Billing Account**: Business account used by billing, with unique account identifier, unique IBAN, unique tax identifier, status, and descriptive customer data. Additional matching algorithms may also evaluate non-unique business attributes when configured.
- **Payment Match Result**: Relationship result linking a payment to a billing account or describing why no valid or unique match was found, including MATCHED, UNMATCHED, or AMBIGUOUS status.
- **Handoff Request**: Operator-triggered request to pass one payment forward, with request timestamp, eligibility result, and execution status.
- **Output File**: Dedicated local file generated for handoff, with file location, creation timestamp, related payment identifier, and generation result.
- **Application Log Entry**: Time-ordered event record describing operations, outcomes, and diagnostic context.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: In test runs, operators can complete end-to-end flow (import file, verify matching, request handoff for one payment) in under 10 minutes for a standard sample batch.
- **SC-002**: At least 95% of valid payment records in provided sample files are successfully loaded and visible in payment views without manual data correction.
- **SC-003**: For all three supported CSV input profiles, at least 95% of valid records are correctly converted into the target database structure.
- **SC-004**: For files containing mixed-quality records, 100% of invalid records are reported with a clear rejection reason visible in file details.
- **SC-005**: At least 95% of eligible handoff requests result in a generated local output file linked to the correct payment record.
- **SC-006**: In usability review, at least 80% of test operators report that the interface is clear and navigation between key pages is straightforward.
- **SC-007**: In prepared test datasets, 100% of payments with a valid unique matching identifier are assigned the expected match result after a matching run or re-run.

## Assumptions

- The solution is a prototype intended for controlled internal use, not for production-grade reliability or compliance.
- Operators use desktop web browsers; mobile-specific optimization is outside this scope.
- Exactly three CSV input profiles are defined and mapped to known local folder paths before test execution.
- Billing account data is maintained within this application and treated as the source for matching during prototype testing.
- Billing system handoff is represented by generating local output files; direct online integration is out of scope for this feature.
- Basic access control exists in the surrounding environment and is not specified as part of this feature.

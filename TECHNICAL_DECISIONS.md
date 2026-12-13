# TECHNICAL DECISIONS LOG — KVG CAMPUS 360

## ADR-001: Multi-Module Maven Structure with Shared Spring Boot Backend
- **Decision:** Organize the repository as a 3-module Maven project (`backend`, `web-app`, `desktop-app`) under a shared parent `pom.xml`.
- **Rationale:** Enforces strict separation between centralized Java business logic/persistence (`backend`) and presentation layers (`web-app` Vaadin, `desktop-app` JavaFX) with zero duplicated rules and one MySQL 8 database.

## ADR-002: Java 21 LTS Target & Spring Boot 3.4.3 / Vaadin 24.6 / JavaFX 21
- **Decision:** Target Java 21 LTS (`maven.compiler.release=21`) with Spring Boot 3.4.3, Spring Security 6, Hibernate/JPA, Flyway, Vaadin 24.6.5, and OpenJFX 21.0.6.
- **Note on Host JDK:** The current workstation has JDK 25.0.2 installed and does not yet have JDK 21 or Maven installed. Targeting `--release 21` compiles on JDK 21+ when JDK 21 is installed, whereas running Maven/Spring Boot/Vaadin directly under JDK 25 should be verified once Maven is installed (see `BUGS_AND_FIXES.md`).

## ADR-003: Single-Active-HOD Enforcement at Database Level
- **Decision:** `hod_appointments` includes a MySQL virtual generated column `active_lock TINYINT GENERATED ALWAYS AS (IF(is_active, 1, NULL)) VIRTUAL` with `UNIQUE KEY uk_one_active_hod_per_dept (department_id, active_lock)`.
- **Rationale:** Guarantees at the relational database level that no department can ever have two active HODs concurrently, while preserving unlimited historical ended appointments (`is_active = FALSE` -> `active_lock = NULL`).

## ADR-004: OpenPDF + Apache POI for Reporting
- **Decision:** Use OpenPDF (`com.github.librepdf:openpdf`) for deterministic Java-generated PDFs (report cards, hall tickets, receipts, ID cards) and Apache POI (`poi-ooxml`) for Excel exports.
- **Rationale:** Pure Java, lightweight, zero external runtime dependencies, and clean programmatic control over versioned snapshots.

## ADR-005: Unverified VTU Regulations Guardrail
- **Decision:** Seed the 7 VTU schemes (`2010`, `2015`, `2017`, `2018`, `2021`, `2022`, `2025`) in `V2`, but keep `scheme_versions` unpopulated/marked `AWAITING_VERIFICATION` until verified official circulars are configured by an authorized administrator.
- **Rationale:** Prevents silent academic or progression errors from unverified provisional rules.

## ADR-006: Production-Safe Seed Data Separation
- **Decision:** `V2__seed_core_rbac_and_kvg_institution.sql` seeds only institutional metadata, roles, permissions, and VTU scheme headers — zero hardcoded passwords, synthetic students, or demo accounts.
- **Rationale:** Keeps production Flyway migrations clean and secure; demo data will live in a separate `dev`/`demo`-only loader.

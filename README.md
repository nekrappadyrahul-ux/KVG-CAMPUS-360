# KVG CAMPUS 360

**One College. One Platform. Every Academic and Campus Service.**

Enterprise College ERP, Student Academic Management, Faculty Management & Smart Campus Ecosystem for **K.V.G. College of Engineering, Sullia, Karnataka** (affiliated with **Visvesvaraya Technological University (VTU), Belagavi**).

> **Project Status:** Phase 0/1 Foundation Initialized (Maven multi-module structure, MySQL 8 Flyway baseline schema & RBAC/KVGCE seed migration, environment configuration templates, and full living documentation suite). Java source implementation begins at Phase 1 (`backend` Security + Auth + User/Role Entities) — see [`PROJECT_PROGRESS.md`](PROJECT_PROGRESS.md) and [`CONTINUATION_PROMPT.md`](CONTINUATION_PROMPT.md).

---

## Architecture Overview

KVG CAMPUS 360 uses a **Java-centric shared-backend architecture**:

- **`backend/`** — Spring Boot 3.4.3 REST API, Spring Security (JWT + refresh token rotation), Spring Data JPA / Hibernate, Flyway migrations, VTU Regulation & SGPA/CGPA Calculation Engine, OpenPDF / Apache POI reporting, JavaMail, and WhatsApp Business Cloud API integration interface.
- **`web-app/`** — Vaadin 24 Java server-side Web ERP client communicating with `backend/` services and sharing one centralized MySQL 8 database.
- **`desktop-app/`** — JavaFX 21 Windows desktop ERP client consuming the same `backend/` REST API and security model.
- **`database/`** — Migration references, seed scripts, and MySQL backup/restore scripts.
- **`documents/`** — Architecture, API, database, user manual, and VTU regulation verification documentation.
- **`deployment/`** — Docker Compose and environment variable templates (`.env.example`).

---

## Repository Structure

```text
KVG-CAMPUS-360/
├── backend/
│   ├── pom.xml
│   └── src/main/resources/
│       ├── application.yml
│       └── db/migration/
│           ├── V1__baseline_schema.sql
│           └── V2__seed_core_rbac_and_kvg_institution.sql
├── web-app/
│   ├── pom.xml
│   └── src/main/resources/application.yml
├── desktop-app/
│   └── pom.xml
├── database/
├── documents/
├── deployment/
│   └── environment-examples/.env.example
├── docker-compose.yml
├── pom.xml
├── README.md
├── PROJECT_PROGRESS.md
├── IMPLEMENTATION_CHECKLIST.md
├── SYSTEM_ARCHITECTURE.md
├── DATABASE_SCHEMA.md
├── TECHNICAL_DECISIONS.md
├── BUGS_AND_FIXES.md
└── CONTINUATION_PROMPT.md
```

---

## Living Documentation Index

| Document | Purpose |
| :--- | :--- |
| [`PROJECT_PROGRESS.md`](PROJECT_PROGRESS.md) | Current status, completed deliverables, exact stopping point, next task |
| [`IMPLEMENTATION_CHECKLIST.md`](IMPLEMENTATION_CHECKLIST.md) | Full 17-phase vertical-slice checklist & 24 acceptance criteria tracking |
| [`SYSTEM_ARCHITECTURE.md`](SYSTEM_ARCHITECTURE.md) | Layered Java architecture, module boundaries, RBAC & security model, VTU engine design |
| [`DATABASE_SCHEMA.md`](DATABASE_SCHEMA.md) | Complete MySQL 8 relational schema documentation (all 13 table groups) |
| [`TECHNICAL_DECISIONS.md`](TECHNICAL_DECISIONS.md) | Architecture Decision Records (ADRs), stack versions, security & VTU verification rules |
| [`BUGS_AND_FIXES.md`](BUGS_AND_FIXES.md) | Environment audit findings, toolchain prerequisites, and known issues |
| [`CONTINUATION_PROMPT.md`](CONTINUATION_PROMPT.md) | Ready-to-paste continuation prompt to resume seamlessly from the exact checkpoint |

---

## Prerequisites & Setup (For Continuation / Deployment)

1. **Java**: JDK 21 LTS recommended (current host has JDK 25.0.2; Maven `release=21` is configured, see [`BUGS_AND_FIXES.md`](BUGS_AND_FIXES.md)).
2. **Maven**: Apache Maven 3.9+ (must be installed/added to `PATH` on the host before running builds).
3. **MySQL 8.0**: Either local MySQL 8 or Docker Desktop running `docker compose up -d`.
4. **Environment Variables**: Copy `deployment/environment-examples/.env.example` to `.env` and set strong secrets (`DB_PASSWORD`, `DB_ROOT_PASSWORD`, `JWT_SECRET`, `DOCUMENT_SIGNING_SECRET`). Never commit `.env`.

### Planned Build & Run Commands (once Maven & MySQL are active and Phase 1+ Java sources are added)

```powershell
# Start MySQL 8 via Docker
docker compose --env-file .env up -d

# Compile & run tests across all modules
mvn clean test

# Run Backend API (port 8080)
mvn -pl backend spring-boot:run

# Run Vaadin Web App (port 8081)
mvn -pl web-app spring-boot:run

# Run JavaFX Desktop App
mvn -pl desktop-app javafx:run
```

# BUGS, BLOCKERS & ENVIRONMENT NOTES — KVG CAMPUS 360

## Current Environment Blockers (Action Required Before Running `mvn` / MySQL)

1. **Maven Not Installed on Host (`mvn` missing from `PATH`)**
   - **Observed:** `mvn -version` failed with `CommandNotFoundException`.
   - **Fix / Action:** Install Apache Maven 3.9+ (e.g., `winget install Apache.Maven` or extract Maven binary and add `bin/` to `PATH`) or generate a Maven Wrapper (`mvnw.cmd`) once Maven is available.

2. **MySQL Server / Docker Daemon Not Running**
   - **Observed:** `mysql` CLI is not installed; `docker info` failed because Docker Desktop Linux Engine pipe (`//./pipe/dockerDesktopLinuxEngine`) is not running.
   - **Fix / Action:** Start Docker Desktop and run `docker compose --env-file .env up -d` (using a copied `.env` from `deployment/environment-examples/.env.example`), or install MySQL 8.0 locally and create database `kvg_campus_360`.

3. **JDK Version Mismatch Check (`JDK 25.0.2` installed vs `Java 21 LTS` target)**
   - **Observed:** `java -version` and `javac -version` report `25.0.2`. No JDK 21 folder is present in `C:\Program Files\Java`.
   - **Impact:** `pom.xml` sets `<maven.compiler.release>21</maven.compiler.release>`. While `javac 25` can emit Java 21 bytecode, Spring Boot 3.4.x / ByteBuddy / Mockito / Vaadin 24 annotation processors or bytecode tools may emit warnings or compatibility issues on JDK 25 runtime.
   - **Fix / Action:** Install Eclipse Temurin / Oracle JDK 21 LTS and set `JAVA_HOME` to JDK 21 for guaranteed Spring Boot 3.4 + JavaFX 21 + Vaadin 24 LTS alignment.

## Code Bugs
- None recorded yet (Java source implementation begins in Phase 1). All future compile, test, migration, or runtime bugs and their resolutions must be logged here.

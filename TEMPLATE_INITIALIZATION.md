# Template Initialization Guide

Use this guide when starting a new project from this template.

---

## 1. Starting a New Project with an AI Agent

Open this repository in your IDE/agent and give a prompt like:

> **Example Prompt:**
> "Initialize this template for a new project:
> - **Project name:** `billing-service`
> - **groupId:** `com.acme.billing`
> - **artifactId:** `billing-monolith`
> - **Base package:** `com.acme.billing`
> - **First bounded context:** `invoice` (replace the sample `order` context)
> - **Database name:** `billing_db`
> - **Migrations:** `Flyway` (default) or `Liquibase`
> - **Keep:** PostgreSQL, jOOQ, Kafka Transactional Outbox"

The agent will follow [AGENTS.md](AGENTS.md) to rename all Maven coordinates, packages, configs, migrations, and ArchUnit rules, and scaffold your first bounded context.

---

## 2. Template Placeholders Reference

| Placeholder / Default | Where It Appears | Replace With |
| :--- | :--- | :--- |
| `com.template.project` | All `pom.xml` files, Kotlin `package` & `import` statements, `Application.kt`, `ArchitectureTest.kt` | Your `groupId` / base package (e.g. `com.acme.billing`) |
| `project-monolith` | Root `pom.xml`, leaf `<parent><artifactId>`, `application.yml` (`spring.application.name`) | Your `artifactId` (e.g. `billing-monolith`) |
| `Project Monolith Template` | Root `pom.xml` `<name>` | Human-readable project name |
| `app_db` / `app_user` / `app_password` | `docker-compose.yml`, `application.yml` | Your DB name & local credentials |
| `project-postgres` / `project-kafka` | `docker-compose.yml` `container_name` | Your project container names |
| `order` | Sample bounded context across all modules, `V1__init_order_and_outbox.sql`, `OrderBeanConfig.kt`, `OrderEndToEndTest.kt` | Your first bounded context (or keep as reference while building yours) |
| `Flyway` (`db/migration/`) | `bootstrap/pom.xml`, `application.yml`, `db/migration/V1__*.sql` | Keep Flyway (default), or ask the agent to switch to **Liquibase** (`db/changelog/`) |

---

## 3. Local Development Commands

### Start Local Infrastructure (PostgreSQL + Kafka)
```bash
docker compose up -d
```

### Build & Run All Tests (Unit + ArchUnit + Testcontainers E2E)
```bash
# Linux / macOS
./mvnw test

# Windows
.\mvnw.cmd test
```

> **Notes:**
> - If `./mvnw` has not been bootstrapped yet in your environment, run `mvn wrapper:wrapper` once with a local Maven installation, or run `mvn test` directly.
> - On Windows with Docker Desktop (`desktop-linux` context), if Testcontainers cannot find Docker, set `$env:DOCKER_HOST = "npipe:////./pipe/dockerDesktopLinuxEngine"` before running `mvn test`.

### Run the Application Locally
```bash
mvn -pl bootstrap -am spring-boot:run
```

*(PostgreSQL runs on host port `15432` by default in `docker-compose.yml` to avoid colliding with local Postgres on `5432`. Override with `DB_PORT` or `SERVER_PORT` env vars if needed.)*

### Health Check
```bash
curl http://localhost:8080/actuator/health
```

# Kotlin + Spring Boot Hexagonal DDD CQRS Template

A reusable **Kotlin + Spring Boot Modular Monolith** template implementing **Hexagonal Architecture (Ports & Adapters)**, **Domain-Driven Design (DDD)**, **CQRS** (JPA write + jOOQ read), **Transactional Outbox** with Kafka, and **Composition Root** wiring.

---

## Documentation

| Document | Purpose |
| :--- | :--- |
| [AGENTS.md](AGENTS.md) | Architectural rules, module boundaries, and the **New Project Initialization Playbook** for AI agents |
| [TEMPLATE_INITIALIZATION.md](TEMPLATE_INITIALIZATION.md) | Human quick-start, example agent prompts, and placeholder reference |
| [kotlin_spring_boot_hexagonal_ddd_cqrs_architecture_template.md](kotlin_spring_boot_hexagonal_ddd_cqrs_architecture_template.md) | Full architectural specification, diagrams, and naming conventions |

---

## Tech Stack

- **Java 21** · **Kotlin 2.1** · **Spring Boot 3.4** · **Maven (Flattened Multi-Module)**
- **Write Path:** Hibernate / JPA + PostgreSQL + Flyway
- **Read Path:** jOOQ SQL projections (bypasses Hibernate & aggregates)
- **Messaging:** Apache Kafka + Polling Transactional Outbox (`FOR UPDATE SKIP LOCKED`)
- **Verification:** JUnit 5 + **ArchUnit** (`ArchitectureTest`) + **Testcontainers** (`OrderEndToEndTest`)

---

## Quick Start

1. **Start local PostgreSQL (`localhost:15432`) and Kafka (`localhost:9092`):**
   ```bash
   docker compose up -d
   ```

2. **Run all unit, ArchUnit, and Testcontainers E2E tests:**
   ```bash
   mvn test
   ```

3. **Run the application:**
   ```bash
   mvn -pl bootstrap -am spring-boot:run
   ```
   *(Set `SERVER_PORT=18080` if port `8080` is in use or reserved on Windows.)*

4. **Health check:**
   ```bash
   curl http://localhost:8080/actuator/health
   ```

# AGENTS.md

This repository is a **Kotlin + Spring Boot Modular Monolith** template following **Hexagonal Architecture (Ports & Adapters)**, **DDD**, **CQRS**, **Transactional Outbox**, and **Composition Root** patterns.

For the full architectural specification, see [kotlin_spring_boot_hexagonal_ddd_cqrs_architecture_template.md](kotlin_spring_boot_hexagonal_ddd_cqrs_architecture_template.md).

---

## 1. Non-Negotiable Architectural Rules

1. **Flattened Maven Modules Only:** All leaf modules live in the root `pom.xml`. Never create intermediate aggregator `pom.xml` files inside `domain/`, `application/`, or `infrastructure/`.
2. **Pure Kotlin Domain (`domain-model`, `domain-ports`, `domain-usecase`):**
   - **ZERO** Spring (`org.springframework.*`), JPA (`jakarta.persistence.*`), jOOQ (`org.jooq.*`), Jackson (`com.fasterxml.jackson.*`), or Kafka (`org.apache.kafka.*`) imports.
   - **NEVER** add `kotlin-spring` or `kotlin-jpa` compiler plugins to `domain-*` POMs.
   - **NEVER** annotate domain classes with `@Service`, `@Component`, or `@Transactional`.
3. **Strict Module Dependencies:**
   - `domain-model` → no internal dependencies.
   - `domain-ports` → depends ONLY on `domain-model`.
   - `domain-usecase` → depends ONLY on `domain-ports` and `domain-model`.
   - `app-*` (`app-rest`, `app-messaging`) → depends on `domain-ports` (never `domain-usecase`, never `infra-*`).
   - `infra-*` (`infra-persistence`, `infra-external`, `infra-messaging`) → depends on `domain-ports` (never `domain-usecase`, never `app-*`). Only `infra-messaging` may depend on `infra-persistence` for shared Transactional Outbox access.
   - `bootstrap` → Composition Root; depends on `domain-usecase`, `app-*`, and `infra-*`.
4. **End-to-End CQRS:**
   - **Write path:** `CommandController` → `port.api.command` → `domain-usecase` → `domain-model` Aggregate → `Jpa*RepositoryAdapter` + `DomainEventOutbox` inside `TransactionRunner.executeInTransaction { ... }`.
   - **Read path:** `QueryController` → `port.api.query` → `port.spi.*ReadRepository` → `Jooq*ReadAdapter` returning flat `*View` DTOs directly (bypassing Hibernate and domain aggregates).
5. **Domain Events vs. Integration Events:**
   - Internal Domain Events live in `domain-model` using domain types (`OrderId`, `Money`).
   - External Integration Events live in `infra-messaging` (outbound) or `app-messaging` (inbound) as flat, versioned DTOs (`*V1Event`).

---

## 2. New Project Initialization Playbook (For AI Agents)

When the user asks you to initialize or start a new project from this template (e.g., providing a project name, `groupId`, `artifactId`, base package, or first bounded context), follow these steps in order:

### Step 1: Confirm Identity & Scope
Ensure you have (or ask the user if missing):
- `groupId` (replaces `com.template.project`)
- `artifactId` (replaces `project-monolith`)
- `basePackage` (usually equals `groupId`, e.g. `com.acme.billing`)
- `projectName` & `dbName` (replaces `Project Monolith Template`, `project-monolith`, `app_db`)
- **First bounded context** (e.g. `invoice`, `wallet`, `booking`) and whether to **replace** or **keep** the sample `order` vertical slice.
- **Database migration tool:** **Flyway** (default) or **Liquibase**.
- Whether Kafka (`app-messaging` + `infra-messaging`) and `infra-external` are needed immediately or kept as stubs.

### Step 2: Update Maven Coordinates (`pom.xml`)
Update:
- Root `pom.xml`: `<groupId>`, `<artifactId>`, `<name>`, `<description>`, and every internal `<dependency><groupId>` in `<dependencyManagement>`.
- Every leaf `pom.xml` (9 files): `<parent><groupId>`, `<parent><artifactId>`, and internal `<dependency><groupId>`.
- `bootstrap/pom.xml`: `<mainClass>` in `spring-boot-maven-plugin` to `<basePackage>.bootstrap.ApplicationKt`.

### Step 3: Rename Base Package (`com.template.project` → `<basePackage>`)
In all 9 modules (`src/main/kotlin` and `src/test/kotlin`):
- Move source directories from `com/template/project/...` to `<basePackage_as_path>/...`.
- Update all `package` and `import` statements.
- Update `bootstrap/.../Application.kt` annotations:
  - `@SpringBootApplication(scanBasePackages = ["<basePackage>"])`
  - `@EntityScan(basePackages = ["<basePackage>.infrastructure.persistence"])`
  - `@EnableJpaRepositories(basePackages = ["<basePackage>.infrastructure.persistence"])`
- Update `bootstrap/.../ArchitectureTest.kt`:
  - `@AnalyzeClasses(packages = ["<basePackage>"], ...)`

### Step 4: Update Runtime & Local Dev Configuration
- `bootstrap/src/main/resources/application.yml`: update `spring.application.name`, `DB_NAME`, and `app.kafka.topics.*`.
- `docker-compose.yml`: update `container_name` prefixes and `POSTGRES_DB`.
- `bootstrap/src/main/resources/db/migration/V1__init_order_and_outbox.sql`: keep `outbox_messages`, and replace/rename `orders` and `order_lines` if replacing the `order` sample.
- **If the user chooses Liquibase instead of Flyway:**
  1. In `bootstrap/pom.xml`, replace `flyway-core` and `flyway-database-postgresql` with `org.liquibase:liquibase-core`.
  2. In `bootstrap/src/main/resources/application.yml`, replace `spring.flyway` with `spring.liquibase.change-log: classpath:db/changelog/db.changelog-master.yaml`.
  3. Remove `db/migration/` and create `bootstrap/src/main/resources/db/changelog/db.changelog-master.yaml` plus `001-init-<context>-and-outbox.sql` (including `outbox_messages`).

### Step 5: Replace or Adapt Sample Bounded Context (`order`)
If replacing `order` with the user's first context `<context>`:
- Mirror the exact package structure across modules (`domain/model/<context>`, `domain/port/<context>/{api,spi}`, `domain/usecase/<context>`, `application/rest/<context>`, `application/messaging/<context>`, `infrastructure/persistence/<context>/{write,read}`, `infrastructure/messaging/<context>`, `bootstrap/config/<Context>BeanConfig.kt`).
- Keep `infrastructure/persistence/outbox/` (`OutboxMessageEntity`, `OutboxMessageJpaRepository`, `SpringTransactionRunner`) as shared infrastructure.

### Step 6: Verify
1. Run pure domain unit tests and full Maven build/tests (`./mvnw test` or `mvn test`).
2. Confirm `ArchitectureTest` passes (zero framework imports in `domain.*`, strict layer boundaries).
3. If Docker is running, verify `OrderEndToEndTest` (or the new context's E2E test) passes with Testcontainers.
4. Update `README` / `TEMPLATE_INITIALIZATION.md` or remove template-only docs if the user wants a clean project repo.

---

## 3. Checklist for Adding a New Bounded Context

When adding a new context `<ctx>` to an initialized project:
1. `domain-model`: Aggregates, Entities, Value Objects, Domain Events, Domain Exceptions under `domain.model.<ctx>`.
2. `domain-ports`: Commands/Queries/Views & `port.api` interfaces under `domain.port.<ctx>.api`; repository/gateway/outbox SPIs under `domain.port.<ctx>.spi`.
3. `domain-usecase`: `*Handler` implementations of `port.api` under `domain.usecase.<ctx>`.
4. `infra-persistence`: Flyway migration `V<N>__...sql`, JPA entities/mappers/write adapter under `infrastructure.persistence.<ctx>.write`, jOOQ read adapter under `infrastructure.persistence.<ctx>.read`.
5. `infra-messaging` (if publishing events): `*V1Event`, mapper, and `OutboxDomainEventAdapter` support.
6. `app-rest`: Split `*CommandController` and `*QueryController`, DTOs, mappers, and exception handling.
7. `bootstrap`: `<Ctx>BeanConfig` `@Configuration` wiring handlers as `@Bean`s, plus E2E tests.

# Project Architecture Template: Hexagonal + DDD + CQRS (Kotlin & Spring Boot)

> **Template Purpose:** This document serves as a reusable architectural blueprint for building maintainable **Kotlin + Spring Boot Modular Monoliths** using **Hexagonal Architecture (Ports & Adapters)**, **Domain-Driven Design (DDD)**, **CQRS**, **Transactional Outbox Integration Events**, and Mark Seemann's **Composition Root** pattern.

---

## 1. Core Architectural Principles

1. **Compile-Time Boundary Enforcement via Flattened Maven Modules:** Every architectural layer—and the internal separation of domain models from use cases—is an isolated Maven module declared directly in the root `pom.xml`. Intermediate aggregator POMs (`domain/pom.xml`, `application/pom.xml`, `infrastructure/pom.xml`) are omitted to eliminate boilerplate while preserving strict compile-time dependency rules.
2. **Pure, Framework-Free Domain:** The `domain-*` modules contain **zero Spring, JPA, jOOQ, Jackson, or HTTP dependencies**. They rely solely on `kotlin-stdlib`, keeping core business logic fast to test, portable, and immune to framework churn.
3. **Explicit Hexagonal Ports (`API` & `SPI`):**
   * **`port.api` (Inbound / Driving Ports):** Contracts the domain *exposes* to external callers. Invoked by `app-*` driving adapters and implemented by `domain-usecase`.
   * **`port.spi` (Outbound / Driven Ports):** Service Provider Interfaces the domain *requires* from the outside world. Invoked by `domain-usecase` and implemented by `infra-*` driven adapters.
4. **End-to-End CQRS (Write vs. Read Split):**
   * **Write Path (Commands):** Flows through `app-rest` $\rightarrow$ Command `port.api` $\rightarrow$ `domain-model` Aggregates $\rightarrow$ Hibernate/JPA persistence + Transactional Outbox.
   * **Read Path (Queries):** Flows through `app-rest` $\rightarrow$ Query `port.api` $\rightarrow$ Query `port.spi` $\rightarrow$ jOOQ SQL projections returning flat read DTOs directly, bypassing Hibernate and heavy domain aggregates.
5. **Domain Events vs. Integration Events:** Internal **Domain Events** stay pure and in-process within the bounded context. External **Integration Events** are versioned, flat DTOs translated at the infrastructure boundary and published reliably via a **Transactional Outbox**.
6. **Composition Root (`bootstrap`):** Inspired by Mark Seemann's *Composition Root* pattern, `bootstrap` sits at the top of the dependency graph. It is the **only** module that sees all implementations and wires the object graph together via Spring Boot.

---

## 2. Architecture Diagrams

### 2.1 Flattened Maven Module Dependency Graph (Compile-Time)

Arrows point **strictly inward** toward the core domain. Neither `app-*` nor `infra-*` can reference `domain-usecase` implementations or each other, and `domain-model` can never reference services or ports.

```mermaid
flowchart TB
    subgraph CR["Composition Root"]
        BOOT["bootstrap<br/>(Spring Boot App, Bean Wiring, Config)"]
    end

    subgraph APP["Application Layer (Driving Adapters)"]
        APP_REST["app-rest<br/>(Command & Query REST Controllers)"]
        APP_MSG["app-messaging<br/>(Event Consumers, Listeners)"]
    end

    subgraph INFRA["Infrastructure Layer (Driven Adapters)"]
        INFRA_DB["infra-persistence<br/>(JPA Write + Outbox / jOOQ Read)"]
        INFRA_EXT["infra-external<br/>(External HTTP / gRPC Clients)"]
        INFRA_MSG["infra-messaging<br/>(Outbox Relay & Integration Events)"]
    end

    subgraph DOM["Domain Layer (Pure Kotlin - Zero Frameworks)"]
        DOM_UC["domain-usecase<br/>(Implements port.api, Calls port.spi)"]
        DOM_PORTS["domain-ports<br/>(port.api & port.spi Interfaces)"]
        DOM_MODEL["domain-model<br/>(Aggregates, Entities, VOs, Domain Events)"]
    end

    %% Composition Root wires everything together
    BOOT --> APP_REST
    BOOT --> APP_MSG
    BOOT --> INFRA_DB
    BOOT --> INFRA_EXT
    BOOT --> INFRA_MSG
    BOOT --> DOM_UC

    %% Adapters only depend on domain-ports (and domain-model transitively)
    APP_REST --> DOM_PORTS
    APP_MSG --> DOM_PORTS
    INFRA_DB --> DOM_PORTS
    INFRA_EXT --> DOM_PORTS
    INFRA_MSG --> DOM_PORTS

    %% Internal Domain dependencies (strictly one-way)
    DOM_UC --> DOM_PORTS
    DOM_UC --> DOM_MODEL
    DOM_PORTS --> DOM_MODEL
```

### 2.2 Runtime Flow: CQRS (`API` / `SPI`) & Transactional Outbox

```mermaid
flowchart LR
    Client(["HTTP Client"])
    Broker(["Message Broker<br/>(Kafka / RabbitMQ)"])

    subgraph Application["Application Layer (app-rest)"]
        CmdCtrl["OrderCommandController<br/>(POST / PUT / DELETE)"]
        QryCtrl["OrderQueryController<br/>(GET)"]
    end

    subgraph Domain["Domain Layer (Pure Kotlin)"]
        direction TB
        subgraph WriteSide["Write Side (Commands)"]
            InCmd["«port.api»<br/>PlaceOrder"]
            CmdHandler["PlaceOrderHandler<br/>(domain-usecase)"]
            Agg["Order Aggregate<br/>+ OrderPlacedEvent<br/>(domain-model)"]
            OutRepo["«port.spi»<br/>OrderRepository"]
            OutEvt["«port.spi»<br/>DomainEventOutbox"]
        end

        subgraph ReadSide["Read Side (Queries)"]
            InQry["«port.api»<br/>GetOrderSummary"]
            QryHandler["GetOrderSummaryHandler<br/>(domain-usecase)"]
            OutRead["«port.spi»<br/>OrderReadRepository"]
        end
    end

    subgraph Infrastructure["Infrastructure Layer"]
        JpaAdapter["JpaOrderRepositoryAdapter<br/>(Hibernate / JPA)"]
        OutboxAdapter["JpaOutboxAdapter<br/>(Maps Domain -> Integration Event)"]
        JooqAdapter["JooqOrderReadAdapter<br/>(jOOQ SQL Projection)"]
        Relay["OutboxRelayPublisher<br/>(infra-messaging)"]
        DB[("PostgreSQL<br/>(Domain Tables + Outbox Table)")]
    end

    %% Write Flow
    Client -->|POST /orders| CmdCtrl
    CmdCtrl -->|Command| InCmd
    InCmd -.->|implemented by| CmdHandler
    CmdHandler --> Agg
    CmdHandler --> OutRepo
    CmdHandler --> OutEvt
    OutRepo -.->|implemented by| JpaAdapter
    OutEvt -.->|implemented by| OutboxAdapter
    JpaAdapter -->|Same TX| DB
    OutboxAdapter -->|Same TX| DB

    %% Outbox Relay Flow
    DB -.->|Poll / CDC| Relay
    Relay -->|OrderPlacedV1Event| Broker

    %% Read Flow
    Client -->|GET /orders/:id| QryCtrl
    QryCtrl -->|Query| InQry
    InQry -.->|implemented by| QryHandler
    QryHandler --> OutRead
    OutRead -.->|implemented by| JooqAdapter
    JooqAdapter -->|Flat View DTO<br/>Bypasses Aggregate| DB
```

---

## 3. Flattened Maven Multi-Module Structure

All leaf modules are registered directly in the **single root `pom.xml`**. Folders (`domain/`, `application/`, `infrastructure/`) are purely organizational directories—**no intermediate `pom.xml` files are needed**.

### 3.1 Root `pom.xml` Module Declaration

```xml
<project>
    <modelVersion>4.0.0</modelVersion>
    <groupId>com.company.project</groupId>
    <artifactId>project-monolith</artifactId>
    <version>1.0.0-SNAPSHOT</version>
    <packaging>pom</packaging>

    <!-- All leaf modules declared directly; no intermediate aggregator POMs -->
    <modules>
        <!-- Domain (Pure Kotlin) -->
        <module>domain/domain-model</module>
        <module>domain/domain-ports</module>
        <module>domain/domain-usecase</module>

        <!-- Application (Driving Adapters) -->
        <module>application/app-rest</module>
        <module>application/app-messaging</module>

        <!-- Infrastructure (Driven Adapters) -->
        <module>infrastructure/infra-persistence</module>
        <module>infrastructure/infra-external</module>
        <module>infrastructure/infra-messaging</module>

        <!-- Composition Root -->
        <module>bootstrap</module>
    </modules>
</project>
```

> **Optional Flat Layout:** If you prefer zero folder nesting, place `domain-model/`, `app-rest/`, `infra-persistence/`, etc. directly at the repository root and update `<module>` paths accordingly.

### 3.2 Directory Tree

Replace `<project>` with your project prefix (e.g., `billing`, `shop`) and `<context>` with your DDD Bounded Context (e.g., `order`, `inventory`).

```text
<project>-monolith/
├── pom.xml                                  # Single Parent POM (dependencyManagement, Kotlin & Spring Boot versions)
│
├── domain/                                  # Organizational folder only (NO pom.xml)
│   ├── domain-model/                        # Core DDD building blocks (Zero internal/external deps)
│   │   ├── pom.xml
│   │   └── src/main/kotlin/com/company/<project>/domain/model/
│   │       └── <context>/
│   │           ├── Order.kt                 # Aggregate Root
│   │           ├── OrderLine.kt             # Entity
│   │           ├── Money.kt                 # Value Object (@JvmInline / data class)
│   │           ├── OrderId.kt               # Strongly-typed ID
│   │           ├── OrderPlacedEvent.kt      # Pure Domain Event (in-process)
│   │           ├── OrderPricingService.kt   # Pure Domain Service (multi-aggregate rules, zero I/O)
│   │           └── OrderDomainException.kt  # Domain Exception
│   │
│   ├── domain-ports/                        # All API (Inbound) & SPI (Outbound) Port Contracts
│   │   ├── pom.xml                          # Depends ONLY on: domain-model
│   │   └── src/main/kotlin/com/company/<project>/domain/port/
│   │       └── <context>/
│   │           ├── api/                     # Inbound / Driving Ports (Exposed by Domain)
│   │           │   ├── command/
│   │           │   │   ├── PlaceOrderCommand.kt
│   │           │   │   └── PlaceOrder.kt            # Inbound Command Port (API)
│   │           │   └── query/
│   │           │       ├── GetOrderSummaryQuery.kt
│   │           │       ├── OrderSummaryView.kt      # Flat CQRS Read Model
│   │           │       └── GetOrderSummary.kt       # Inbound Query Port (API)
│   │           └── spi/                     # Outbound / Driven Ports (Required by Domain)
│   │               ├── OrderRepository.kt           # Write-side Aggregate Repository (SPI)
│   │               ├── OrderReadRepository.kt       # Read-side Projection Port (SPI)
│   │               ├── PaymentGateway.kt            # External Service Port (SPI)
│   │               ├── DomainEventOutbox.kt         # Outbound Event Recording Port (SPI)
│   │               └── TransactionRunner.kt         # Transaction Boundary Port (SPI)
│   │
│   └── domain-usecase/                      # Concrete Implementations of port.api
│       ├── pom.xml                          # Depends ONLY on: domain-ports, domain-model
│       └── src/main/kotlin/com/company/<project>/domain/usecase/
│           └── <context>/
│               ├── command/
│               │   └── PlaceOrderHandler.kt         # Implements port.api.command.PlaceOrder
│               └── query/
│                   └── GetOrderSummaryHandler.kt    # Implements port.api.query.GetOrderSummary
│
├── application/                             # Organizational folder only (NO pom.xml)
│   ├── app-rest/                            # HTTP / REST Driving Adapter (avoid naming this 'api')
│   │   ├── pom.xml                          # Depends on: domain-ports, Spring Web
│   │   └── src/main/kotlin/com/company/<project>/application/rest/
│   │       └── <context>/
│   │           ├── OrderCommandController.kt        # Write endpoints (POST, PUT, PATCH, DELETE)
│   │           ├── OrderQueryController.kt          # Read endpoints (GET)
│   │           ├── dto/                             # HTTP Request / Response DTOs
│   │           ├── mapper/                          # DTO <-> Command/View Kotlin mappers
│   │           └── error/                           # Domain Exception -> HTTP ProblemDetail handler
│   │
│   └── app-messaging/                       # Async Driving Adapters (Broker Consumers, Schedulers)
│       ├── pom.xml                          # Depends on: domain-ports, Spring Messaging/Kafka
│       └── src/main/kotlin/com/company/<project>/application/messaging/
│           └── <context>/
│               ├── dto/
│               │   └── PaymentCapturedV1Event.kt    # Incoming External Integration Event DTO
│               └── PaymentCapturedConsumer.kt       # Translates Integration Event -> Command port.api
│
├── infrastructure/                          # Organizational folder only (NO pom.xml)
│   ├── infra-persistence/                   # Database Adapters (Hibernate/JPA Write + jOOQ Read)
│   │   ├── pom.xml                          # Depends on: domain-ports, Spring Data JPA, jOOQ, Flyway
│   │   └── src/main/kotlin/com/company/<project>/infrastructure/persistence/
│   │       ├── outbox/
│   │       │   ├── OutboxMessageEntity.kt           # Transactional Outbox JPA table entity
│   │       │   └── SpringTransactionRunner.kt       # Implements port.spi.TransactionRunner
│   │       └── <context>/
│   │           ├── write/
│   │           │   ├── OrderJpaEntity.kt            # JPA Entity (isolated from Domain Aggregate)
│   │           │   ├── OrderJpaMapper.kt            # OrderJpaEntity <-> Order Aggregate mapper
│   │           │   └── JpaOrderRepositoryAdapter.kt # Implements port.spi.OrderRepository
│   │           └── read/
│   │               └── JooqOrderReadAdapter.kt      # Implements port.spi.OrderReadRepository (jOOQ)
│   │
│   ├── infra-external/                      # Third-Party API Clients
│   │   ├── pom.xml                          # Depends on: domain-ports, RestClient/WebClient
│   │   └── src/main/kotlin/com/company/<project>/infrastructure/external/
│   │       └── payment/
│   │           └── StripePaymentGatewayAdapter.kt   # Implements port.spi.PaymentGateway
│   │
│   └── infra-messaging/                     # Outbound Integration Events & Outbox Relay
│       ├── pom.xml                          # Depends on: domain-ports, infra-persistence (or shared outbox), Kafka
│       └── src/main/kotlin/com/company/<project>/infrastructure/messaging/
│           └── <context>/
│               ├── contract/
│               │   └── OrderPlacedV1Event.kt        # Versioned External Integration Event DTO
│               ├── mapper/
│               │   └── OrderEventMapper.kt          # DomainEvent -> IntegrationEvent translator
│               ├── OutboxDomainEventAdapter.kt      # Implements port.spi.DomainEventOutbox
│               └── OutboxRelayPublisher.kt          # Polls / streams Outbox table to Kafka/RabbitMQ
│
└── bootstrap/                               # Composition Root (Executable Spring Boot Module)
    ├── pom.xml                              # Depends on: domain-usecase, app-*, infra-*
    └── src/
        ├── main/
        │   ├── kotlin/com/company/<project>/bootstrap/
        │   │   ├── Application.kt           # @SpringBootApplication entry point
        │   │   └── config/
        │   │       ├── OrderBeanConfig.kt   # Wires Domain Handlers & Adapters as Spring Beans
        │   │       ├── JooqConfig.kt        # jOOQ DSLContext setup
        │   │       └── SecurityConfig.kt    # App-wide security configuration
        │   └── resources/
        │       ├── application.yml
        │       └── db/migration/            # Flyway / Liquibase migrations (including outbox table)
        └── test/
            └── kotlin/com/company/<project>/bootstrap/
                ├── ArchitectureTest.kt      # ArchUnit rules enforcing Hexagonal & DDD invariants
                └── OrderEndToEndTest.kt     # Testcontainers integration tests (PostgreSQL + Broker)
```

---

## 4. Detailed Layer Breakdown

### 4.1 Domain Layer (`domain-*`)

Splitting the domain into three pure Kotlin modules provides maximum compile-time enforcement:

1. **`domain-model`** *(zero dependencies)*:
   * **Contents:** Aggregate Roots, Entities, Value Objects (`@JvmInline value class` / immutable `data class`), **Domain Events**, Domain Exceptions, and stateless **Pure Domain Services**.
   * **Compile-Time Guarantee:** Because `domain-model` has no dependency on `domain-ports` or `domain-usecase`, Maven physically prevents entities from ever importing or calling use cases, repositories, or external services.
2. **`domain-ports`** *(depends only on `domain-model`)*:
   * **Contents:**
     * `port.api`: Inbound / Driving port interfaces, immutable `Command` / `Query` objects, and lightweight CQRS `View` read models.
     * `port.spi`: Outbound / Driven port interfaces (`OrderRepository`, `OrderReadRepository`, `PaymentGateway`, `DomainEventOutbox`, `TransactionRunner`).
   * **Compile-Time Guarantee:** Serves as the sole contract visible to `app-*` and `infra-*` adapters, keeping `domain-usecase` implementations completely hidden from adapters.
3. **`domain-usecase`** *(depends only on `domain-ports` and `domain-model`)*:
   * **Contents:** Concrete Command and Query Handlers implementing `port.api` interfaces by coordinating `domain-model` aggregates and calling `port.spi` interfaces.
   * **Visibility:** Only visible to `bootstrap` for Composition Root bean wiring.

> **Optional 2-Module Domain Simplification:**
> If your team prefers fewer modules, you can merge `domain-ports` into `domain-usecase` (naming it `domain-service`). Keep `domain-model` separate so entities still cannot import services, and use Kotlin `internal` visibility on handlers + ArchUnit rules to prevent adapters from referencing concrete implementations directly.

> **Why no MapStruct in `domain`?**
> Mapping between external DTOs / JPA Entities and Domain types is strictly an **Adapter** concern (`app-*` and `infra-*`). In Kotlin, concise extension functions (`fun OrderJpaEntity.toDomain(): Order`) and named arguments are null-safe, refactor-friendly, and avoid KAPT/KSP build overhead. Keep `domain-*` 100% library-free.

### 4.2 Application Layer (`app-*` — Driving Adapters & CQRS)

* **Naming Note:** Because the domain uses `port.api` for inbound ports, always name the REST module **`app-rest`** (never `api`) so the two concepts never collide.
* **CQRS Split in `app-rest`:**
  * **Command Controllers (`OrderCommandController`):** Handle state-mutating HTTP verbs (`POST`, `PUT`, `PATCH`, `DELETE`). Validate request syntax (`@Valid`), map HTTP DTOs to Domain `Command` objects, and invoke Command `port.api` interfaces. Return minimal acknowledgments (`201 Created` with resource ID, `202 Accepted`, or `204 No Content`).
  * **Query Controllers (`OrderQueryController`):** Handle side-effect-free `GET` requests. Map path/query parameters to `Query` objects and invoke Query `port.api` interfaces returning flat `*View` projections.
  * **Pragmatic CQRS Shortcut:** For trivial read-only queries with zero authorization or domain rules, `OrderQueryController` may optionally invoke a Read `port.spi` (`OrderReadRepository`) directly rather than creating a pass-through handler in `domain-usecase`.

### 4.3 Infrastructure Layer (`infra-*` — Driven Adapters & CQRS Persistence)

Every `infra-*` module implements `port.spi` interfaces using concrete technologies:

* **Write Path (`infra-persistence/.../write/` — Hibernate/JPA + PostgreSQL):**
  * Implements `OrderRepository` (`port.spi`).
  * Maps between dedicated JPA Entities (`OrderJpaEntity`) and rich `domain-model` Aggregates inside a single ACID transaction, guaranteeing invariant enforcement and optimistic locking (`@Version`).
* **Read Path (`infra-persistence/.../read/` — jOOQ + PostgreSQL / Read Store):**
  * Implements `OrderReadRepository` (`port.spi`).
  * Uses **jOOQ** (or Spring `JdbcClient`, or a dedicated read store like Redis/MongoDB) to query PostgreSQL tables/views directly into flat `OrderSummaryView` records.
  * **Completely bypasses `domain-model` Aggregates and Hibernate**, eliminating lazy-loading traps, entity hydration overhead, and N+1 query bugs.

### 4.4 Domain Events vs. Integration Events & Transactional Outbox

Keep internal and external events strictly decoupled—they serve different boundaries and evolve on different schedules:

| Dimension | Domain Event | Integration Event |
| :--- | :--- | :--- |
| **Module** | `domain-model` | `infra-messaging` *(or a dedicated `contracts` module)* |
| **Scope** | Internal to a single Bounded Context (in-process) | Cross-context or cross-service (Kafka / RabbitMQ) |
| **Payload Types** | Rich Domain Value Objects (`OrderId`, `Money`) | Flat, primitive, versioned DTOs (`String`, `BigDecimal`) |
| **Versioning** | Refactored freely with internal domain code | Explicitly versioned (`OrderPlacedV1Event`) for backward compatibility |
| **Naming** | `<Noun><PastParticiple>Event` (`OrderPlacedEvent`) | `<Noun><PastParticiple>V<N>Event` (`OrderPlacedV1Event`) |

**Reliable Publishing via Transactional Outbox:**
1. The Command Handler executes Aggregate logic, which records a pure `OrderPlacedEvent`.
2. Within the **same PostgreSQL transaction** (`TransactionRunner`), `JpaOrderRepositoryAdapter` saves the Aggregate and `OutboxDomainEventAdapter` translates `OrderPlacedEvent` $\rightarrow$ `OrderPlacedV1Event` (JSON) and inserts a row into the `outbox_messages` table.
3. A background relay (`OutboxRelayPublisher` via polling or Debezium CDC) reads unpublished rows from `outbox_messages`, publishes `OrderPlacedV1Event` to Kafka/RabbitMQ, and marks the row published.
4. **Result:** Eliminates the dual-write problem (DB commit succeeds while broker publish fails) and ensures internal domain refactors never break downstream consumers.

### 4.5 Composition Root (`bootstrap/`)

Per **Mark Seemann's Composition Root** pattern, `bootstrap` is the single place where all concrete classes are composed as close as possible to application startup:

* Contains `@SpringBootApplication`.
* Holds `@Configuration` classes (`OrderBeanConfig`) that instantiate pure Kotlin `domain-usecase` handlers via `@Bean` methods and inject concrete `infra-*` SPI adapters.
* Owns `application.yml`, Flyway/Liquibase migrations (including the `outbox_messages` table), security config, ArchUnit tests, and Testcontainers end-to-end tests.
* Contains **zero business logic**.

---

## 5. Naming Conventions Guide (`API` / `SPI` + DDD + CQRS)

Use packages (`port.api` and `port.spi`) to convey port direction cleanly, keeping interface names idiomatic and readable without noisy suffixes (or add `Api`/`Spi` suffixes only if your team prefers explicitness at call sites):

| Concept | Module | Package / Naming Pattern | Example | Purpose |
| :--- | :--- | :--- | :--- | :--- |
| **Aggregate / Entity** | `domain-model` | `<Noun>` | `Order`, `OrderLine` | Core domain state & invariant enforcement. |
| **Value Object** | `domain-model` | `<Noun>` | `Money`, `OrderId` | Immutable, identity-less domain primitives. |
| **Domain Event** | `domain-model` | `<Noun><PastParticiple>Event` | `OrderPlacedEvent` | Pure internal domain fact (in-process). |
| **Pure Domain Service** | `domain-model` | `<Concept>DomainService` | `PricingDomainService` | Stateless cross-aggregate rules (zero I/O). |
| **Command DTO** | `domain-ports` | `port.api.command` / `<Verb><Noun>Command` | `PlaceOrderCommand` | Write-side intent to mutate state. |
| **Query DTO** | `domain-ports` | `port.api.query` / `<Verb><Noun>Query` | `GetOrderSummaryQuery` | Read-side request with no side effects. |
| **Read Model (CQRS)** | `domain-ports` | `port.api.query` / `<Noun><Purpose>View` | `OrderSummaryView` | Flat read projection returned by Queries. |
| **Inbound Port (`API`)** | `domain-ports` | `port.api.*` / `<Verb><Noun>` *(or `...UseCase`)* | `PlaceOrder`, `GetOrderSummary` | Contract exposed by Domain to Driving Adapters. |
| **Outbound Write Port (`SPI`)** | `domain-ports` | `port.spi` / `<Aggregate>Repository` | `OrderRepository` | Write-side Aggregate persistence SPI. |
| **Outbound Read Port (`SPI`)** | `domain-ports` | `port.spi` / `<Concept>ReadRepository` | `OrderReadRepository` | Read-side flat projection query SPI. |
| **Outbound External (`SPI`)** | `domain-ports` | `port.spi` / `<Capability>Gateway` | `PaymentGateway` | Third-party integration SPI. |
| **Outbound Event (`SPI`)** | `domain-ports` | `port.spi` / `DomainEventOutbox` | `DomainEventOutbox` | Records Domain Events for Outbox translation. |
| **Use Case Handler** | `domain-usecase` | `<Verb><Noun>Handler` | `PlaceOrderHandler`, `GetOrderSummaryHandler` | Concrete implementation of an `API` port. |
| **REST Driving Adapter** | `app-rest` | `<Resource>(Command\|Query)Controller` | `OrderCommandController`, `OrderQueryController` | HTTP entry points split by CQRS intent. |
| **Messaging Driving Adapter** | `app-messaging` | `<Event>Consumer` | `PaymentCapturedConsumer` | Consumes external events & invokes `API` ports. |
| **Write Driven Adapter** | `infra-persistence` | `Jpa<Aggregate>RepositoryAdapter` | `JpaOrderRepositoryAdapter` | Hibernate/JPA implementation of write `SPI`. |
| **Read Driven Adapter** | `infra-persistence` | `Jooq<Concept>ReadAdapter` | `JooqOrderReadAdapter` | jOOQ SQL implementation of read `SPI`. |
| **Integration Event DTO** | `infra-messaging` | `<Noun><PastParticiple>V<N>Event` | `OrderPlacedV1Event` | Versioned external broker contract DTO. |
| **Wiring Config** | `bootstrap` | `<Context>BeanConfig` | `OrderBeanConfig` | Composes Handlers & Adapters as Spring Beans. |

---

## 6. Handling Cross-Cutting Concerns Purely

### 6.1 Dependency Injection Without `@Service` in Domain

Wire pure Kotlin handlers explicitly in `bootstrap`:

```kotlin
// bootstrap/src/main/kotlin/.../config/OrderBeanConfig.kt
@Configuration
class OrderBeanConfig {

    @Bean
    fun placeOrder(
        orderRepository: OrderRepository,
        paymentGateway: PaymentGateway,
        domainEventOutbox: DomainEventOutbox,
        transactionRunner: TransactionRunner,
    ): PlaceOrder = PlaceOrderHandler(
        orderRepository = orderRepository,
        paymentGateway = paymentGateway,
        domainEventOutbox = domainEventOutbox,
        transactionRunner = transactionRunner,
    )

    @Bean
    fun getOrderSummary(
        orderReadRepository: OrderReadRepository,
    ): GetOrderSummary = GetOrderSummaryHandler(
        orderReadRepository = orderReadRepository,
    )
}
```

### 6.2 Transaction Management Without `@Transactional` in Domain

Keep Spring's `@Transactional` out of `domain-usecase` using an explicit `TransactionRunner` SPI:

* **In `domain-ports` (`port.spi`):**
  ```kotlin
  interface TransactionRunner {
      fun <T> executeInTransaction(block: () -> T): T
  }
  ```
* **In `infra-persistence`:** Implement `SpringTransactionRunner` using Spring's `TransactionTemplate`.
* **Benefit:** Command Handlers control exact transaction boundaries—for example, calling an external `PaymentGateway` **outside** the DB transaction, then saving the `Order` Aggregate and `DomainEventOutbox` row **together inside** a single short transaction.

### 6.3 Validation Boundaries

* **Input / Format Validation (`app-*`):** Validate HTTP/message structure (required fields, lengths, formats) via Bean Validation (`@Valid`) before constructing Commands or Queries.
* **Business Invariant Validation (`domain-model`):** Enforce domain rules inside Value Object `init { require(...) }` blocks and Aggregate methods, throwing typed Domain Exceptions translated by `app-rest` into RFC 7807 `ProblemDetail` HTTP responses.

---

## 7. Maven Module Dependency Matrix

Use this matrix to audit every leaf `pom.xml`:

| Module | `domain-model` | `domain-ports` | `domain-usecase` | `app-*` | `infra-*` | Spring Boot / Frameworks |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| **`domain-model`** | — | ❌ | ❌ | ❌ | ❌ | ❌ (Pure Kotlin) |
| **`domain-ports`** | ✅ | — | ❌ | ❌ | ❌ | ❌ (Pure Kotlin) |
| **`domain-usecase`** | ✅ | ✅ | — | ❌ | ❌ | ❌ (Pure Kotlin) |
| **`app-*`** | ✅ *(via ports)* | ✅ | ❌ | ❌ | ❌ | ✅ (Spring Web / Messaging) |
| **`infra-*`** | ✅ *(via ports)* | ✅ | ❌ | ❌ | ❌ *(except outbox sharing)* | ✅ (JPA / jOOQ / Clients / Broker) |
| **`bootstrap`** | ✅ | ✅ | ✅ | ✅ | ✅ | ✅ (Full Spring Boot) |

---

## 8. Scaling to Multiple Bounded Contexts

1. **Package-by-Context First:** Keep the flat module set above and isolate contexts via packages inside each module (`...domain.model.order`, `...domain.model.inventory`). Enforce inter-context boundaries with **ArchUnit** tests in `bootstrap`.
2. **Decoupled Cross-Context Communication:** Context A must never import Context B's internal Aggregates or JPA Entities. Communicate via **Integration Events** (or explicit `port.api` calls across contexts).
3. **Microservice Extraction Ready:** Because every bounded context's domain, ports, and adapters are isolated and externalized via versioned Integration Events, extracting a context later means moving its packages into a new `bootstrap` application without rewriting business logic.

---

## 9. New Project Scaffolding Checklist

* [ ] Create a single root `pom.xml` defining `kotlin.version`, `spring-boot.version`, `<dependencyManagement>`, and all leaf `<modules>` directly (no intermediate `domain/pom.xml`, `application/pom.xml`, or `infrastructure/pom.xml`).
* [ ] Configure `kotlin-maven-plugin` in root `pom.xml`; apply `kotlin-spring` and `kotlin-jpa` compiler plugins **only** in `app-*`, `infra-*`, and `bootstrap`—never in `domain-*`.
* [ ] Create `domain-model`, `domain-ports` (`port.api` & `port.spi`), and `domain-usecase` with strictly `kotlin-stdlib` and JUnit 5 dependencies.
* [ ] Create `app-rest` with split `*CommandController` and `*QueryController` classes depending only on `domain-ports` and `spring-boot-starter-web`.
* [ ] Create `infra-persistence` implementing write `port.spi` via Hibernate/JPA + Transactional Outbox and read `port.spi` via jOOQ projections.
* [ ] Create `infra-messaging` translating internal `DomainEvent` objects to versioned `IntegrationEvent` DTOs and relaying the Outbox table to your broker.
* [ ] Create `bootstrap` aggregating all runnable modules, wiring pure domain handlers in `*BeanConfig`, managing Flyway migrations, and packaging the executable JAR.
* [ ] Add an `ArchitectureTest.kt` (**ArchUnit**) in `bootstrap` verifying zero framework imports in `domain.*`, `domain-model` independence, and strict `port.api` / `port.spi` boundaries in CI.
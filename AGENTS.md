# Repository Guide

## Project layout

This repository contains three independent Spring Boot and Maven services under `source_code/`:

- `orderservice/`: HTTP order API, order persistence, and order-created outbox publisher.
- `paymentservice/`: order-created Kafka consumer, payment processing, and payment-result outbox publisher.
- `ledgerservice/`: payment-success Kafka consumer and ledger/account persistence.
- `fintech-infra/docker-compose.yml`: local Kafka/Zookeeper, Redis, and PostgreSQL infrastructure.

Each service owns its own `pom.xml`, Maven wrapper, `application.yaml`, Dockerfile, Java source, and tests. There is no root Maven aggregator or shared Java event-contract module.

## Service responsibilities and main paths

### Order service

- `OrderController` exposes `POST /orders` and `GET /orders/{orderId}`.
- `OrderService.createOrder` creates an order and an `ORDER_CREATED` outbox row in one PostgreSQL transaction.
- `Order` and `OrderRepository` own order persistence and idempotency-key lookup.
- `OutboxPublisher` polls `order_outbox_events` and publishes to `order.created`.
- Entry point: `OrderserviceApplication` (HTTP port 8081; scheduling enabled).

### Payment service

- `PaymentConsumer` consumes `order.created` in group `payment-group`.
- `PaymentService` checks for an existing payment by order ID, invokes a mock bank call with retries, and writes a payment result plus outbox event transactionally.
- `OutboxPublisher` maps `PAYMENT_SUCCESS` to `payment.success` and `PAYMENT_FAILED` to `payment.failed`.
- Entry point: `PaymentserviceApplication` (HTTP port 8082; scheduling and Spring Retry enabled).

### Ledger service

- `LedgerConsumer` consumes `payment.success` in group `ledger-group`.
- `LedgerService` attempts to create debit and credit ledger entries and update the user account balance in one PostgreSQL transaction.
- The system account ID is configured through `ledger.system-account-id` and bound by `LedgerConfig`.
- Entry point: `LedgerserviceApplication` (HTTP port 8083).

## Event flow

1. A client submits an order to `POST /orders` with an `Idempotency-Key` header.
2. The order service persists the order and outbox event in the same database transaction.
3. Its scheduled outbox publisher sends the event to `order.created`.
4. Payment service processes the order and persists a payment result and payment outbox event.
5. Its scheduled publisher sends the result to `payment.success` or `payment.failed`.
6. Ledger service consumes only `payment.success` and records ledger/account changes.

Outbox publishers run every five seconds. Kafka topic names and event types currently appear as string literals in publisher and listener classes. Event classes are duplicated between services; there is no shared contract module.

## Data ownership and transaction boundaries

- Order service owns `orders` and `order_outbox_events` in `order_db`.
- Payment service owns `payments` and `payment_outbox_events` in `payment_db`.
- Ledger service owns `accounts` and `ledger_entries` in `ledger_db`.
- Entities and repositories are in each service's `entity/` and `repository/` packages; outbox entities are under `outbox/`.
- Hibernate schema management currently uses `ddl-auto: update`; there are no checked-in database migrations.
- Business state and corresponding outbox rows are intended to commit together. Kafka publishing happens later and is not part of the database transaction.

## Idempotency and delivery

- Order creation checks `Idempotency-Key`; the database column is unique and non-null.
- Payment processing checks for an existing payment by `orderId`, but that field is not mapped as unique in the database.
- Ledger entries have a unique constraint on `(reference_id, type)` to detect duplicate payment entries.
- Kafka consumers should be treated as at-least-once. Preserve or strengthen database-level deduplication when changing event handling.
- Outbox publishers currently mark events `SENT` immediately after calling asynchronous `KafkaTemplate.send`; inspect send-result/error handling before changing delivery behavior.

## Infrastructure and configuration

- Local infrastructure is defined in `fintech-infra/docker-compose.yml`.
- Per-service ports, Kafka settings, and datasources are defined in `source_code/<service>/src/main/resources/application.yaml`.
- Dockerfiles copy prebuilt JARs from `target/`; Compose currently does not define application containers.
- Redis is provisioned but not used by application code. Payment retry count is currently a constant.
- Check datasource hostnames, ports, and database names against Compose before running services together; the current YAML values do not align with Compose service names/internal PostgreSQL port/database names.

## Build and tests

Build each service from its own directory. For example, on Windows:

```powershell
cd source_code\orderservice
.\mvnw.cmd clean package
```

Repeat for `source_code\paymentservice` and `source_code\ledgerservice`. Run a service's tests with `.mvnw.cmd test` from that service directory. Each currently has one Spring context-load test under `src/test/java`; CI (`.github/workflows/ci.yml`) builds all three services with `-DskipTests`.

## Current caveats to consider before changing behavior

- Order status is not updated from payment result events; `GET /orders/{orderId}` can continue returning `CREATED`.
- Ledger code initializes a missing user account with zero balance and then rejects a debit larger than that balance. The configured system account is not created or balance-updated by the shown logic.
- Ledger balance reads/updates do not use explicit locking or atomic updates.
- The order currency is not propagated in the order-created event or payment/ledger models.
- Producer/consumer JSON serialization settings and topic provisioning are not explicitly documented/configured.
- POMs declare Java 17 and Spring Boot 4.0.5, while CI/Docker use Java 21; payment service also pins `spring-boot-starter-aop` to 3.3.13.
- CI skips tests; the current test suite does not cover business flows, retries, idempotency, or outbox delivery.

When modifying a flow, review the producer, event shape, consumer, persistence model, and service configuration together. Keep database ownership within the owning service and avoid introducing synchronous cross-service database access.

## Agent workflow

Before modifying code:

1. Inspect the relevant implementation and its tests.
2. Trace the complete flow across producer, event, consumer, persistence,
   and configuration when the change crosses service boundaries.
3. Explain the proposed change before making architectural changes.
4. Prefer the smallest change that satisfies the requirement.

When implementing:

- Preserve service database ownership.
- Preserve asynchronous Kafka communication unless explicitly asked to change it.
- Do not introduce synchronous cross-service database access.
- Do not add dependencies without explaining why.
- Do not silently change event contracts.
- Do not silently change transaction boundaries.
- Do not weaken idempotency or duplicate-event protection.

For payment and ledger changes, explicitly consider:

- duplicate requests
- duplicate Kafka delivery
- retries
- concurrent processing
- transaction rollback
- partial failures
- financial consistency

After modifying code:

1. Run the relevant tests.
2. Report exactly which tests were run.
3. Report failures rather than hiding or bypassing them.
4. Show the important files changed.
5. Explain any architectural tradeoffs.
6. Do not claim a change is verified if tests were not executed.
7. Do not make unrelated formatting, refactoring, or cleanup changes.

## Architectural decision discipline

Known caveats documented in this file are not automatic authorization
to fix them.

For example, if Codex discovers:
- database configuration mismatches
- stale order status
- outbox reliability problems
- ledger concurrency issues
- missing event contracts
- migration limitations

it should identify the issue and propose a solution, but should not
automatically refactor unrelated areas while implementing another task.

Architectural changes require explicit approval.
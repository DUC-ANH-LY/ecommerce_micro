# Transactional Outbox & Inbox Pattern for Create Order Saga

This document defines the comprehensive architectural and technical implementation guide for integrating the **Transactional Outbox Pattern** and **Inbox (Idempotent Consumer) Pattern** into the **Create Order Saga** distributed transaction workflow across the e-commerce microservices ecosystem.

---

## 1. Executive Summary & Problem Statement

### 1.1 The Dual-Write Problem in Current Architecture

In the current implementation of the Create Order Saga, microservices perform two distinct, non-atomic operations across separate infrastructure boundaries:

1. **Local Database Write**: Persisting domain state changes (e.g., saving an order in MySQL via JPA in [CreateOrderCommandHandler.java](file:///home/ducanh/Downloads/ecommerce_micro/order-service/src/main/java/com/ecommerce/order_service/application/command/imp/CreateOrderCommandHandler.java#L63)).
2. **Message Broker Publish**: Emitting asynchronous commands or reply events directly to Apache Kafka using `KafkaTemplate` (e.g., in [KafkaCommandProducer.java](file:///home/ducanh/Downloads/ecommerce_micro/order-service/src/main/java/com/ecommerce/order_service/infrastructure/messaging/KafkaCommandProducer.java#L30), [KafkaInventoryCommandConsumer.java](file:///home/ducanh/Downloads/ecommerce_micro/inventory-service/src/main/java/com/ecommerce/inventory_service/infrastructure/messaging/KafkaInventoryCommandConsumer.java#L56), and [KafkaPaymentCommandConsumer.java](file:///home/ducanh/Downloads/ecommerce_micro/payment-service/src/main/java/com/ecommerce/payment_service/infrastructure/messaging/KafkaPaymentCommandConsumer.java#L32)).

> [!WARNING]
> **Critical Vulnerability: Distributed Race Conditions & Inconsistency**
> Because database transactions and Kafka message publishing cannot be wrapped in a single Two-Phase Commit (2PC) transaction without severe performance degradation, the system is exposed to fatal dual-write failures:
>
> - **Scenario A (Kafka Down / App Crash post-DB commit)**: `orderRepository.save(order)` succeeds and commits, but the application crashes or Kafka connection times out before `messageProducer.sendCheckInventoryCommand(...)` completes. The order remains stuck in `PENDING` state forever, and the saga never progresses.
> - **Scenario B (DB Rollback post-Kafka publish)**: If message publishing happens inside a transactional boundary and succeeds, but the subsequent database commit fails (e.g., constraint violation or deadlock), downstream services (`inventory-service`, `payment-service`) will execute side effects for an order that does not exist in the database.

#### Visualizing the Dual-Write Problem (Why Outbox is Required)

When a microservice writes to its local database and attempts to directly publish a message without a transactional outbox table, any crash or network failure between the two operations results in permanent data inconsistency:

![The Dual-Write Problem - Why Outbox is Needed](../images/outbox.png)

---

## 2. Architectural Solution: Transactional Outbox & Inbox

To guarantee **At-Least-Once Delivery** and **Eventual Consistency** without two-phase commits, we decouple domain state persistence from message publishing using the **Transactional Outbox Pattern**.

### 2.1 Core Mechanics

1. **Atomic Local Transaction**: When a service modifies a domain entity (e.g., creating an order or deducting stock), it simultaneously inserts a message record into an `outbox_messages` table within the **same local ACID database transaction**.
2. **Asynchronous Message Relay**: A separate background publisher (Polling Scheduler or Change Data Capture / CDC) reads unpublished records from the `outbox_messages` table, publishes them to Kafka, and marks them as `PUBLISHED`.
3. **Idempotent Inbox (Consumer Deduplication)**: Because at-least-once delivery can produce duplicate messages during network retries, consumers record processed message identifiers in an `inbox_messages` table within their local transaction to guarantee **Exactly-Once Processing semantics**.

#### Visualizing the Duplicate Processing Problem (Why Inbox is Required)

When a message broker redelivers a message due to a lost acknowledgment or a consumer crash during processing, an idempotent consumer inbox is required to prevent duplicate database transactions and race conditions:

![The Duplicate Processing Problem - Why Inbox is Needed](../images/inbox.png)

### 2.2 Complete Outbox & Inbox Sequence Diagram

```mermaid
sequenceDiagram
    autonumber
    actor Client
    participant OrderService as Order Service (Command Handler)
    participant OrderDB as MySQL (order_db)
    participant Relay as Outbox Relay Scheduler / CDC
    participant Kafka as Kafka Broker
    participant InventoryService as Inventory Service (Consumer)
    participant InventoryDB as MySQL (inventory_db)

    Client->>OrderService: POST /api/orders
    Note over OrderService, OrderDB: Single Local ACID Transaction
    OrderService->>OrderDB: 1. INSERT INTO orders (status = 'PENDING')
    OrderService->>OrderDB: 2. INSERT INTO outbox_messages (topic, payload, status='PENDING')
    OrderDB-->>OrderService: COMMIT Transaction
    OrderService-->>Client: 201 Created (Order Pending)

    Note over Relay, Kafka: Asynchronous Message Relaying
    loop Every 2 Seconds / CDC Stream
        Relay->>OrderDB: SELECT * FROM outbox_messages WHERE status = 'PENDING' FOR UPDATE
        Relay->>Kafka: Publish CheckInventoryCommand to topic
        Kafka-->>Relay: ACK (Offset committed)
        Relay->>OrderDB: UPDATE outbox_messages SET status = 'PUBLISHED'
    end

    Note over InventoryService, InventoryDB: Idempotent Inbox Processing
    Kafka->>InventoryService: Consume CheckInventoryCommand
    InventoryService->>InventoryDB: Check if message_id exists in inbox_messages
    alt Already Processed (Duplicate)
        InventoryService-->>Kafka: ACK and Ignore
    else New Message
        Note over InventoryService, InventoryDB: Single Local ACID Transaction
        InventoryService->>InventoryDB: 1. Verify & Reserve Stock
        InventoryService->>InventoryDB: 2. INSERT INTO inbox_messages (message_id, status='PROCESSED')
        InventoryService->>InventoryDB: 3. INSERT INTO outbox_messages (InventoryReplyEvent)
        InventoryDB-->>InventoryService: COMMIT Transaction
    end
```

---

## 3. Detailed Technical Implementation Plan

### 3.1 Database Schema & JPA Entities

We introduce two new tables in each participating microservice database (`order_db`, `inventory_db`, `payment_db`). Since all services currently utilize Hibernate `ddl-auto: update` (as seen in [order-service application.yml](file:///home/ducanh/Downloads/ecommerce_micro/order-service/src/main/resources/application.yml#L11)), defining JPA entities will automatically provision the required schemas.

#### Table: `outbox_messages`

| Column Name      | Data Type      | Nullable | Description                                               |
| :--------------- | :------------- | :------- | :-------------------------------------------------------- |
| `id`             | `VARCHAR(36)`  | No (PK)  | Unique UUID for the outbox message.                       |
| `aggregate_type` | `VARCHAR(255)` | No       | Domain aggregate type (e.g., `ORDER`, `INVENTORY`).       |
| `aggregate_id`   | `VARCHAR(255)` | No       | ID of the aggregate (e.g., `orderId`).                    |
| `event_type`     | `VARCHAR(255)` | No       | Command/Event class name (e.g., `CheckInventoryCommand`). |
| `topic`          | `VARCHAR(255)` | No       | Target Kafka topic name.                                  |
| `payload`        | `LONGTEXT`     | No       | JSON-serialized message payload.                          |
| `status`         | `VARCHAR(50)`  | No       | `PENDING`, `PROCESSING`, `PUBLISHED`, or `FAILED`.        |
| `retry_count`    | `INT`          | No       | Number of publish attempts (default `0`).                 |
| `error_message`  | `TEXT`         | Yes      | Last exception message if publishing failed.              |
| `created_at`     | `TIMESTAMP`    | No       | Creation timestamp for ordering.                          |
| `processed_at`   | `TIMESTAMP`    | Yes      | Timestamp when successfully published to Kafka.           |

#### Table: `inbox_messages` (For Consumer Idempotency)

| Column Name    | Data Type      | Nullable | Description                                                  |
| :------------- | :------------- | :------- | :----------------------------------------------------------- |
| `id`           | `VARCHAR(36)`  | No (PK)  | Unique Message/Command ID received from Kafka.               |
| `handler_name` | `VARCHAR(255)` | No       | Consumer handler identifier (e.g., `CheckInventoryHandler`). |
| `processed_at` | `TIMESTAMP`    | No       | Timestamp when the message was successfully processed.       |

---

### 3.2 Refactoring Message Producers

#### 1. Order Service (`order-service`)

- **Current Behavior**: [KafkaCommandProducer.java](file:///home/ducanh/Downloads/ecommerce_micro/order-service/src/main/java/com/ecommerce/order_service/infrastructure/messaging/KafkaCommandProducer.java#L24-L31) directly sends commands to Kafka via `KafkaTemplate.send()`.
- **Refactored Behavior**:
  - Replace `KafkaTemplate.send()` in `KafkaCommandProducer` with calls to an `OutboxService.saveMessage(...)` method.
  - Ensure [CreateOrderCommandHandler.java](file:///home/ducanh/Downloads/ecommerce_micro/order-service/src/main/java/com/ecommerce/order_service/application/command/imp/CreateOrderCommandHandler.java#L38) and [OrderCreateSagaOrchestrator.java](file:///home/ducanh/Downloads/ecommerce_micro/order-service/src/main/java/com/ecommerce/order_service/application/saga/imp/OrderCreateSagaOrchestrator.java#L32) execute within a `@Transactional` boundary so that `orders` and `outbox_messages` are persisted atomically.

```diff
--- a/order-service/src/main/java/com/ecommerce/order_service/infrastructure/messaging/KafkaCommandProducer.java
+++ b/order-service/src/main/java/com/ecommerce/order_service/infrastructure/messaging/KafkaCommandProducer.java
@@ -21,12 +21,21 @@ public class KafkaCommandProducer implements SagaMessageProducerPort {

-  private final KafkaTemplate<String, Object> kafkaTemplate;
+  private final OutboxRepository outboxRepository;
+  private final ObjectMapper objectMapper;

   @Override
+  @Transactional
   public void sendCheckInventoryCommand(String orderId, List<InventoryItemInfo> items) {
     List<InventoryItemRequest> requests =
         items.stream()
             .map(item -> new InventoryItemRequest(item.productId(), item.quantity()))
             .toList();
     CheckInventoryCommand command = new CheckInventoryCommand(orderId, requests);
-    kafkaTemplate.send("inventory-check-commands-topic", command);
+
+    OutboxMessageJpaEntity outbox = OutboxMessageJpaEntity.builder()
+        .id(UUID.randomUUID().toString())
+        .aggregateType("ORDER")
+        .aggregateId(orderId)
+        .eventType(CheckInventoryCommand.class.getSimpleName())
+        .topic("inventory-check-commands-topic")
+        .payload(objectMapper.writeValueAsString(command))
+        .status(OutboxStatus.PENDING)
+        .createdAt(LocalDateTime.now())
+        .build();
+    outboxRepository.save(outbox);
   }
```

#### 2. Inventory (`inventory-service`) & Payment (`payment-service`)

- Refactor [KafkaInventoryCommandConsumer.java](file:///home/ducanh/Downloads/ecommerce_micro/inventory-service/src/main/java/com/ecommerce/inventory_service/infrastructure/messaging/KafkaInventoryCommandConsumer.java#L53-L61) and [KafkaPaymentCommandConsumer.java](file:///home/ducanh/Downloads/ecommerce_micro/payment-service/src/main/java/com/ecommerce/payment_service/infrastructure/messaging/KafkaPaymentCommandConsumer.java#L30-L37).
- Wrap command processing and reply event generation in a single `@Transactional` service method. Instead of calling `kafkaTemplate.send("inventory-replies-topic", response)`, save the `InventoryReplyEvent` / `PaymentReplyEvent` into the local `outbox_messages` table.

---

### 3.3 Outbox Message Relaying Architecture

We evaluate two primary architectural options for relaying outbox table rows to Apache Kafka:

| Feature / Criteria | Option A: Polling Publisher (Spring `@Scheduled`)  | Option B: CDC (Debezium + Kafka Connect)                       |
| :----------------- | :------------------------------------------------- | :------------------------------------------------------------- |
| **Complexity**     | **Low** (Self-contained in Spring Boot app)        | **Medium-High** (Requires Kafka Connect & Debezium containers) |
| **Database Load**  | **Low-Medium** (Periodic `SELECT` polling queries) | **Very Low** (Reads MySQL binary logs / binlog directly)       |
| **Latency**        | **Near Real-Time** (1–3 second polling interval)   | **Real-Time** (Sub-second push via binlog events)              |
| **Infrastructure** | No additional services required                    | Requires running & managing Kafka Connect cluster              |
| **Recommendation** | **Recommended for Immediate Phase 1 Rollout**      | **Recommended as Phase 2 Production Evolution**                |

#### Recommended Phase 1 Approach: Polling Publisher with Lock Contention Handling

We implement an `OutboxRelayScheduler` in each microservice using Spring Boot `@Scheduled`. To support horizontal pod auto-scaling without race conditions (multiple pods publishing the same row), we use database row-level locking:

```sql
-- MySQL 8.0+ concurrency-safe polling query
SELECT * FROM outbox_messages
WHERE status = 'PENDING' AND retry_count < 5
ORDER BY created_at ASC
LIMIT 50
FOR UPDATE SKIP LOCKED;
```

```java
@Component
@RequiredArgsConstructor
@Slf4j
public class OutboxRelayScheduler {

  private final OutboxRepository outboxRepository;
  private final KafkaTemplate<String, String> kafkaTemplate;
  private final ObjectMapper objectMapper;

  @Scheduled(fixedDelayString = "${outbox.relay.interval-ms:2000}")
  @Transactional
  public void relayPendingMessages() {
    List<OutboxMessageJpaEntity> pendingMessages = outboxRepository.findPendingMessagesForUpdate();

    for (OutboxMessageJpaEntity message : pendingMessages) {
      try {
        message.setStatus(OutboxStatus.PROCESSING);

        // Asynchronous send with callback acknowledgment
        CompletableFuture<SendResult<String, String>> future =
            kafkaTemplate.send(message.getTopic(), message.getAggregateId(), message.getPayload());

        future.whenComplete((result, ex) -> {
          if (ex == null) {
            markAsPublished(message.getId());
          } else {
            handlePublishFailure(message.getId(), ex.getMessage());
          }
        });
      } catch (Exception e) {
        handlePublishFailure(message.getId(), e.getMessage());
      }
    }
  }
}
```

---

### 3.4 Idempotent Inbox Implementation (Consumer Deduplication)

To protect against duplicate processing if the outbox relay retries after a network timeout, every Kafka consumer must implement the **Inbox Pattern**:

1. When a message arrives in [KafkaSagaReplyConsumer.java](file:///home/ducanh/Downloads/ecommerce_micro/order-service/src/main/java/com/ecommerce/order_service/infrastructure/messaging/KafkaSagaReplyConsumer.java#L20) or [KafkaInventoryCommandConsumer.java](file:///home/ducanh/Downloads/ecommerce_micro/inventory-service/src/main/java/com/ecommerce/inventory_service/infrastructure/messaging/KafkaInventoryCommandConsumer.java#L31), extract the unique command/event `id` (or aggregate ID + step + status combination).
2. Within the consumer's `@Transactional` boundary:
   - Query `inbox_messages` table by `id`.
   - If a record exists, log `Duplicate message detected, ignoring: {id}` and acknowledge the Kafka offset immediately without re-executing domain logic.
   - If not, insert a new row into `inbox_messages`, execute the domain logic (e.g. `orchestrator.handleInventoryReply(...)`), and commit the transaction.

---

## 4. Phased Implementation Roadmap

### Phase 1: Shared Data Model & Infrastructure Setup

- [x] Create a new package `com.ecommerce.common.outbox` in the `common` module containing standardized enum `OutboxStatus` (`PENDING`, `PROCESSING`, `PUBLISHED`, `FAILED`) and outbox payload DTO interfaces.
- [x] Add `messageId` and `timestamp` fields to all common command and reply event classes in `com.ecommerce.common.command` and `com.ecommerce.common.reply` to support deduplication.

### Phase 2: Order Service Refactoring (`order-service`)

- [x] Create `OutboxMessageJpaEntity` and `InboxMessageJpaEntity` in `order-service` persistence package.
- [x] Create `OutboxRepository` with `@Query` implementing `SELECT ... FOR UPDATE SKIP LOCKED`.
- [x] Refactor `KafkaCommandProducer` to save commands to the outbox table instead of calling `KafkaTemplate`.
- [x] Annotate `CreateOrderCommandHandler.handle(...)` and `OrderCreateSagaOrchestrator.handle*Reply(...)` with `@Transactional`.
- [x] Implement `OrderServiceOutboxRelayScheduler` with configurable retry backoff and dead-letter status logging.

### Phase 3: Inventory & Payment Service Refactoring (`inventory-service`, `payment-service`)

- [x] Replicate outbox and inbox JPA entities and repositories in `inventory-service` and `payment-service`.
- [x] Refactor `KafkaInventoryCommandConsumer` and `KafkaPaymentCommandConsumer` to implement inbox deduplication before handling commands.
- [x] Modify reply generation in inventory and payment handlers to persist `InventoryReplyEvent` and `PaymentReplyEvent` to their local outbox tables.
- [x] Add outbox relay scheduled tasks to both services.

### Phase 4: Observability, Tracing & Monitoring

- [x] **Distributed Tracing Correlation**: Ensure `traceId` and `spanId` (from Micrometer Tracing / MDC) are stored in the outbox record (or embedded in JSON payload headers) and restored when the relay scheduler publishes to Kafka.
- [x] **Prometheus Metrics**: Expose custom Micrometer gauges in all services:
  - `outbox_pending_messages_count`: Monitor lag and alerting threshold (alert if pending count > 100 for more than 5 minutes).
  - `outbox_failed_messages_total`: Counter for dead-lettered/exhausted retry outbox messages.
- [x] Create a Grafana dashboard panel tracking Outbox Publishing Latency and Relay Error Rates.

### Phase 5: Integration & Chaos Testing

- [x] Create a simulation test in `perf_test/` that suspends the Kafka Docker container (`docker pause docker-kafka-1`) while initiating order creation requests via `/api/orders`.
- [x] Verify that orders are successfully saved in `PENDING` state and messages accumulate in `outbox_messages` with status `PENDING`.
- [x] Unpause the Kafka container (`docker unpause docker-kafka-1`) and assert that the relay schedulers automatically recover, drain the outbox, and complete the saga workflows cleanly without duplicates.

---

## 5. Verification & Acceptance Criteria

1. **Zero Dual-Write Loss**: Killing the broker or restarting microservice containers during active order creation never results in orphaned database records or stuck `PENDING` saga states.
2. **At-Least-Once Delivery**: Every outbox record in `PENDING` state is eventually published to Kafka and transitioned to `PUBLISHED`.
3. **Exactly-Once Execution**: Replaying historical Kafka command or reply topics does not cause double inventory deduction or duplicate payment charges due to Inbox deduplication checks.
4. **Automated Schema Provisioning**: Starting services with `ddl-auto: update` successfully creates `outbox_messages` and `inbox_messages` tables with appropriate indexes on `(status, created_at)`.

---

## 6. Change Data Capture (CDC) with Debezium

To support high-throughput deployments without continuous database polling queries (`SELECT ... FOR UPDATE`), this architecture supports **Change Data Capture (CDC)** using **Debezium's Outbox Event Router** via Kafka Connect.

### 6.1 Configuration Overview

When CDC mode is active:

- Spring Boot Polling Relay Schedulers are automatically disabled via `@ConditionalOnProperty(name = "outbox.relay.polling.enabled", havingValue = "true", matchIfMissing = true)`.
- MySQL binary logging (`binlog`) is enabled with `--binlog-format=ROW` and `--binlog-row-image=FULL`.
- Debezium monitors the `outbox_messages` tables across `order_db`, `inventory_db`, and `payment_db`. When a database transaction commits an insert into `outbox_messages`, Debezium reads the binlog event and applies the `EventRouter` Single Message Transform (SMT).

### 6.2 Event Router Mapping

The Debezium Outbox Event Router transforms the MySQL table row directly into a Kafka message:

- **Event ID**: Extracted from `id` column.
- **Message Key**: Extracted from `aggregate_id` column (guarantees partition-level order preservation).
- **Topic Routing**: Dynamically routed to the target Kafka topic specified in the `topic` column using `${routedByValue}`.
- **Message Payload**: The JSON string in `payload` becomes the Kafka record value.
- **Message Headers**: `event_type`, `status`, and `created_at` are propagated in Kafka record headers.

### 6.3 Quick Start (CDC Mode)

1. Start infrastructure services (MySQL with binlog enabled, Kafka, Kafka Connect, and automated init container):
   ```bash
   docker-compose -f docker/docker-compose.yml up -d
   ```
2. **Automated Registration**: The `debezium-init` container in Docker Compose will automatically wait for Kafka Connect to become healthy and register the Debezium Outbox connector without any manual intervention!
   _(Alternatively, you can manually configure or inspect connectors via Kafka UI at `http://localhost:8082`)._
3. Start the microservices (configured with `outbox.cdc.enabled: true` and `outbox.relay.polling.enabled: false`).

### 6.4 Verifying Debezium CDC Outbox

To confirm that the Debezium Outbox Event Router is actively capturing MySQL database changes and streaming them to Kafka without application polling:

#### Step 1: Verify Connector Registration & Health

Check that the `debezium-init` container successfully registered the connector and that tasks are in `RUNNING` state:

```bash
curl -s http://localhost:8083/connectors/debezium-mysql-outbox-connector/status | jq .
```

_(Expected output: `"state": "RUNNING"` for both connector and task. You can also inspect this visually at `http://localhost:8082` under **Kafka Connect -> Connectors**)._

#### Step 2: Trigger an Order Creation Saga

Send an HTTP POST request to `/api/orders` via API Gateway or directly to `order-service`:

```bash
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "123e4567-e89b-12d3-a456-426614174000",
    "items": [
      {
        "productId": "987e6543-e21b-12d3-a456-426614174000",
        "quantity": 1,
        "price": 99.99
      }
    ]
  }'
```

#### Step 3: Assert MySQL Outbox Persistence

Verify that the order transaction committed the outbox record to the database:

```bash
docker exec -i $(docker ps -qf "name=mysql") mysql -uroot -proot order_db -e "SELECT id, aggregate_id, topic, status, created_at FROM outbox_messages ORDER BY created_at DESC LIMIT 1;"
```

_(Note: Because application polling is disabled in CDC mode, `status` remains as `PENDING` in MySQL—Debezium reads the insert asynchronously from the database engine binary log)._

#### Step 4: Verify Debezium Kafka Topic Routing

Consume from the target Kafka topic (`inventory-check-commands-topic`) to assert that Debezium's Event Router automatically routed and published the outbox event:

```bash
docker exec -it $(docker ps -qf "name=kafka") /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server localhost:9092 \
  --topic inventory-check-commands-topic \
  --from-beginning --max-messages 1
```

_(You will see the exact JSON command payload emitted by Debezium, with Kafka record headers preserving the event type and metadata)._

#### Step 5: Verify Zero Application Polling

Check microservice logs to confirm that the Spring Boot polling schedulers are completely dormant:

```bash
docker logs $(docker ps -qf "name=order-service") | grep -i "OrderServiceOutboxRelayScheduler"
```

_(Expected output: Empty / no polling logs, proving 100% of outbox relaying is handled asynchronously by Debezium CDC at the database engine level)._

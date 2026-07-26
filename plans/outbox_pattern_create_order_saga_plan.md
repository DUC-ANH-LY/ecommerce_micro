# Transactional Outbox & Inbox Pattern Plan for Create Order Saga

This document defines the comprehensive architectural and technical implementation plan for integrating the **Transactional Outbox Pattern** and **Inbox (Idempotent Consumer) Pattern** into the **Create Order Saga** distributed transaction workflow across the e-commerce microservices ecosystem.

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

---

## 2. Architectural Solution: Transactional Outbox & Inbox

To guarantee **At-Least-Once Delivery** and **Eventual Consistency** without two-phase commits, we decouple domain state persistence from message publishing using the **Transactional Outbox Pattern**.

### 2.1 Core Mechanics

1. **Atomic Local Transaction**: When a service modifies a domain entity (e.g., creating an order or deducting stock), it simultaneously inserts a message record into an `outbox_messages` table within the **same local ACID database transaction**.
2. **Asynchronous Message Relay**: A separate background publisher (Polling Scheduler or Change Data Capture / CDC) reads unpublished records from the `outbox_messages` table, publishes them to Kafka, and marks them as `PUBLISHED`.
3. **Idempotent Inbox (Consumer Deduplication)**: Because at-least-once delivery can produce duplicate messages during network retries, consumers record processed message identifiers in an `inbox_messages` table within their local transaction to guarantee **Exactly-Once Processing semantics**.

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

We will introduce two new tables in each participating microservice database (`order_db`, `inventory_db`, `payment_db`). Since all services currently utilize Hibernate `ddl-auto: update` (as seen in [order-service application.yml](file:///home/ducanh/Downloads/ecommerce_micro/order-service/src/main/resources/application.yml#L11)), defining JPA entities will automatically provision the required schemas.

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

We will implement an `OutboxRelayScheduler` in each microservice using Spring Boot `@Scheduled`. To support horizontal pod auto-scaling without race conditions (multiple pods publishing the same row), we use database row-level locking:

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

- [ ] Create a new package `com.ecommerce.common.outbox` in the `common` module containing standardized enum `OutboxStatus` (`PENDING`, `PROCESSING`, `PUBLISHED`, `FAILED`) and outbox payload DTO interfaces.
- [ ] Add `messageId` and `timestamp` fields to all common command and reply event classes in `com.ecommerce.common.command` and `com.ecommerce.common.reply` to support deduplication.

### Phase 2: Order Service Refactoring (`order-service`)

- [ ] Create `OutboxMessageJpaEntity` and `InboxMessageJpaEntity` in `order-service` persistence package.
- [ ] Create `OutboxRepository` with `@Query` implementing `SELECT ... FOR UPDATE SKIP LOCKED`.
- [ ] Refactor `KafkaCommandProducer` to save commands to the outbox table instead of calling `KafkaTemplate`.
- [ ] Annotate `CreateOrderCommandHandler.handle(...)` and `OrderCreateSagaOrchestrator.handle*Reply(...)` with `@Transactional`.
- [ ] Implement `OrderServiceOutboxRelayScheduler` with configurable retry backoff and dead-letter status logging.

### Phase 3: Inventory & Payment Service Refactoring (`inventory-service`, `payment-service`)

- [ ] Replicate outbox and inbox JPA entities and repositories in `inventory-service` and `payment-service`.
- [ ] Refactor `KafkaInventoryCommandConsumer` and `KafkaPaymentCommandConsumer` to implement inbox deduplication before handling commands.
- [ ] Modify reply generation in inventory and payment handlers to persist `InventoryReplyEvent` and `PaymentReplyEvent` to their local outbox tables.
- [ ] Add outbox relay scheduled tasks to both services.

### Phase 4: Observability, Tracing & Monitoring

- [ ] **Distributed Tracing Correlation**: Ensure `traceId` and `spanId` (from Micrometer Tracing / MDC) are stored in the outbox record (or embedded in JSON payload headers) and restored when the relay scheduler publishes to Kafka.
- [ ] **Prometheus Metrics**: Expose custom Micrometer gauges in all services:
  - `outbox_pending_messages_count`: Monitor lag and alerting threshold (alert if pending count > 100 for more than 5 minutes).
  - `outbox_failed_messages_total`: Counter for dead-lettered/exhausted retry outbox messages.
- [ ] Create a Grafana dashboard panel tracking Outbox Publishing Latency and Relay Error Rates.

### Phase 5: Integration & Chaos Testing

- [ ] Create a simulation test in `perf_test/` that suspends the Kafka Docker container (`docker pause docker-kafka-1`) while initiating order creation requests via `/api/orders`.
- [ ] Verify that orders are successfully saved in `PENDING` state and messages accumulate in `outbox_messages` with status `PENDING`.
- [ ] Unpause the Kafka container (`docker unpause docker-kafka-1`) and assert that the relay schedulers automatically recover, drain the outbox, and complete the saga workflows cleanly without duplicates.

---

## 5. Verification & Acceptance Criteria

1. **Zero Dual-Write Loss**: Killing the broker or restarting microservice containers during active order creation never results in orphaned database records or stuck `PENDING` saga states.
2. **At-Least-Once Delivery**: Every outbox record in `PENDING` state is eventually published to Kafka and transitioned to `PUBLISHED`.
3. **Exactly-Once Execution**: Replaying historical Kafka command or reply topics does not cause double inventory deduction or duplicate payment charges due to Inbox deduplication checks.
4. **Automated Schema Provisioning**: Starting services with `ddl-auto: update` successfully creates `outbox_messages` and `inbox_messages` tables with appropriate indexes on `(status, created_at)`.

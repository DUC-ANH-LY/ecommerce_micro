# Distributed Transaction: Order Creation Saga

This document details the **Orchestration-based Saga Pattern** used to manage the distributed transaction of creating an order in the e-commerce microservices ecosystem.

---

## 1. Architectural Patterns

To ensure data consistency across multiple database boundaries (Order, Inventory, Payment) without blocking resources using two-phase commit (2PC), the system uses an **Orchestration Saga**:

- **Orchestrator**: `OrderCreateSagaOrchestrator` (located in `order-service`).
- **Communication Channel**: Asynchronous message passing via **Apache Kafka**.
- **Execution Mode**: Asymmetric / Non-blocking.

---

## 2. Order Creation Workflow

The saga consists of several sequential local transactions, coordinated by the orchestrator.

```mermaid
sequenceDiagram
    autonumber
    actor Client
    participant Gateway as API Gateway
    participant OrderService as Order Service (Orchestrator)
    participant Kafka as Kafka Broker
    participant InventoryService as Inventory Service
    participant PaymentService as Payment Service
    participant NotificationService as Notification Service

    Client->>Gateway: POST /api/orders (JWT Auth)
    Gateway->>OrderService: Forward request (X-User-Headers)
    OrderService->>OrderService: Save Order (status = PENDING)
    OrderService->>Kafka: Send CheckInventoryCommand
    Kafka->>InventoryService: Consume CheckInventoryCommand
    InventoryService->>InventoryService: Verify Stock Availability
    InventoryService->>Kafka: Send InventoryReplyEvent (Step: CHECK, SUCCESS)
    Kafka->>OrderService: Consume InventoryReplyEvent

    Note over OrderService, PaymentService: Inventory Check Success -> Process Payment
    OrderService->>Kafka: Send ProcessPaymentCommand
    Kafka->>PaymentService: Consume ProcessPaymentCommand
    PaymentService->>PaymentService: Process Payment Transaction
    PaymentService->>Kafka: Send PaymentReplyEvent (SUCCESS)
    Kafka->>OrderService: Consume PaymentReplyEvent

    Note over OrderService, InventoryService: Payment Success -> Deduct Stock
    OrderService->>Kafka: Send DeductInventoryCommand
    Kafka->>InventoryService: Consume DeductInventoryCommand
    InventoryService->>InventoryService: Deduct Inventory Stock
    InventoryService->>Kafka: Send InventoryReplyEvent (Step: DEDUCT, SUCCESS)
    Kafka->>OrderService: Consume InventoryReplyEvent

    Note over OrderService, NotificationService: All Steps Success -> Complete & Notify
    OrderService->>OrderService: Update Order (status = COMPLETED)
    OrderService->>Kafka: Send SendEmailNotificationCommand
    Kafka->>NotificationService: Send Order Confirmation Email
```

---

## 3. Kafka Topics Flow Diagram

Here is a visual map of the Kafka topics, their producers, and consumers orchestrating the order creation saga:

```mermaid
graph TD
    classDef topic fill:#f9f,stroke:#333,stroke-width:2px;
    classDef service fill:#bbf,stroke:#333,stroke-width:1px;

    OrderService["Order Service (Orchestrator)"]:::service
    InventoryService["Inventory Service"]:::service
    PaymentService["Payment Service"]:::service
    NotificationService["Notification Service"]:::service

    Topic1("inventory-check-commands-topic"):::topic
    Topic2("inventory-replies-topic"):::topic
    Topic3("payment-commands-topic"):::topic
    Topic4("payment-replies-topic"):::topic
    Topic5("inventory-deduct-commands-topic"):::topic
    Topic6("notification-commands-topic"):::topic

    OrderService -- "CheckInventoryCommand" --> Topic1
    Topic1 --> InventoryService

    InventoryService -- "InventoryReplyEvent (CHECK)" --> Topic2
    Topic2 --> OrderService

    OrderService -- "ProcessPaymentCommand" --> Topic3
    Topic3 --> PaymentService

    PaymentService -- "PaymentReplyEvent" --> Topic4
    Topic4 --> OrderService

    OrderService -- "DeductInventoryCommand" --> Topic5
    Topic5 --> InventoryService

    InventoryService -- "InventoryReplyEvent (DEDUCT)" --> Topic2

    OrderService -- "SendEmailNotificationCommand" --> Topic6
    Topic6 --> NotificationService
```

### Kafka Topic Flow Summary

| Topic Name                            | Producer Service    | Consumer Service       | Payload Class / Event          | Description                                                                   |
| :------------------------------------ | :------------------ | :--------------------- | :----------------------------- | :---------------------------------------------------------------------------- |
| **`inventory-check-commands-topic`**  | `order-service`     | `inventory-service`    | `CheckInventoryCommand`        | Commands the inventory service to verify stock availability.                  |
| **`inventory-replies-topic`**         | `inventory-service` | `order-service`        | `InventoryReplyEvent`          | Returns the status (SUCCESS/FAILED) of the inventory check or deduction step. |
| **`payment-commands-topic`**          | `order-service`     | `payment-service`      | `ProcessPaymentCommand`        | Commands the payment service to charge the customer.                          |
| **`payment-replies-topic`**           | `payment-service`   | `order-service`        | `PaymentReplyEvent`            | Returns the status (SUCCESS/FAILED) of the payment authorization.             |
| **`inventory-deduct-commands-topic`** | `order-service`     | `inventory-service`    | `DeductInventoryCommand`       | Commands the inventory service to finalize stock deduction.                   |
| **`notification-commands-topic`**     | `order-service`     | `notification-service` | `SendEmailNotificationCommand` | Triggers sending order confirmation email upon successful completion.         |

---

## 4. Detailed Steps and Topics

### Step 1: Order Initiation

- **Trigger**: Client makes a POST request to `/api/orders`.
- **Action**: `OrderServiceImpl` validates the request, fetches product details via OpenFeign, saves the order in MySQL with status `PENDING`, and calls the orchestrator.
- **Message Dispatched**: `CheckInventoryCommand` sent to **`inventory-check-commands-topic`**.

### Step 2: Inventory Verification

- **Consumer**: `inventory-service` listens to `inventory-check-commands-topic`.
- **Action**: Verifies if the requested items are available in stock.
- **Message Dispatched**: `InventoryReplyEvent` sent to **`inventory-replies-topic`** with step `"CHECK"`.

### Step 3: Payment Authorization

- **Consumer**: `OrderCreateSagaOrchestrator` listens to `inventory-replies-topic`.
- **Action**: If step is `"CHECK"` and status is `"SUCCESS"`, dispatches payment command.
- **Message Dispatched**: `ProcessPaymentCommand` sent to **`payment-commands-topic`**.

### Step 4: Stock Deduction

- **Consumer**: `OrderCreateSagaOrchestrator` listens to `payment-replies-topic`.
- **Action**: If status is `"SUCCESS"`, instructs the inventory service to finalize the stock deduction.
- **Message Dispatched**: `DeductInventoryCommand` sent to **`inventory-deduct-commands-topic`**.

### Step 5: Order Completion & Notification

- **Consumer**: `OrderCreateSagaOrchestrator` listens to `inventory-replies-topic` (step `"DEDUCT"`).
- **Action**: If stock deduction status is `"SUCCESS"`, updates order status in the DB to `COMPLETED`.
- **Message Dispatched**: `SendEmailNotificationCommand` sent to **`notification-commands-topic`** to send the user a confirmation email.

---

## 5. Failure Recovery (Compensating Transactions)

If a local transaction fails, the orchestrator triggers compensating actions to rollback previous operations and preserve system state consistency:

| Failure Stage              | Cause                       | Compensating Action / Rollback                                                                                                 |
| :------------------------- | :-------------------------- | :----------------------------------------------------------------------------------------------------------------------------- |
| **Inventory Verification** | Out of stock                | Order status updated to `CANCELLED`.                                                                                           |
| **Payment Authorization**  | Insufficient funds          | Order status updated to `CANCELLED`.                                                                                           |
| **Stock Deduction**        | DB failure during deduction | Order status updated to `CANCELLED`. _(In a strict saga, a refund command would also be dispatched if payment had succeeded)._ |

---

## 6. Resilience & Exactly-Once Processing (Outbox & Inbox Patterns)

To prevent distributed race conditions, dual-write failures, and duplicate processing during network retries or container restarts, the Create Order Saga integrates the **Transactional Outbox** and **Idempotent Inbox** patterns.

For the complete architectural diagrams, MySQL schema definitions, row-level locking strategies, and phased implementation roadmap, refer to the official design guide:
👉 **[Transactional Outbox & Inbox Pattern for Create Order Saga](file:///home/ducanh/Downloads/ecommerce_micro/docs/outbox_pattern_create_order_saga.md)**

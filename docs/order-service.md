# Order Service (`order-service`)

The Order Service handles the creation, state transitions, and tracking of customer checkout orders.

---

## Core Functions

1. **Checkout Orchestration**: Coordinates the checkout pipeline by making calls to product verification, inventory reservation, and payment capture services.
2. **Order Persistence**: Stores order items, customer IDs, billing details, and statuses.
3. **Transaction Notifications**: Emits events (`OrderCreatedEvent`, etc.) to Apache Kafka upon order lifecycle changes to notify other services.

---

## Technical Specifications

- **Port**: `8085`
- **Tech Stack**: Spring Boot Web, Spring Data JPA, OpenFeign, Kafka.
- **Database**: MySQL.

---

## End-to-End Checkout and Order Creation Flow

The sequence diagram below shows how the Order Service coordinates operations with other services to complete a purchase:

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant Gateway as API Gateway
    participant Order as Order Service
    participant Product as Product Service
    participant Inventory as Inventory Service
    participant Payment as Payment Service
    participant Kafka as Kafka Broker
    participant Notify as Notification Service

    User->>Gateway: POST /api/orders (Authorization: Bearer <Token>)
    Note over Gateway: Authenticates token & extracts X-User-Username
    Gateway->>Order: Forward Request (X-User-Username)

    rect rgb(240, 248, 255)
        Note over Order: Feign Client Queries
        Order->>Product: GET /api/products/{id} (Check product existence & price)
        Product-->>Order: Returns Product Details

        Order->>Inventory: POST /api/inventory/check (Check stock availability)
        Inventory-->>Order: Stock Available

        Order->>Inventory: POST /api/inventory/deduct (Deduct stock)
        Inventory-->>Order: Stock Deducted Successfully
    end

    rect rgb(255, 240, 245)
        Note over Order: Process Payment
        Order->>Payment: POST /api/payments (Submit payment)
        Payment-->>Order: Payment Captured Successfully
    end

    Order->>Order: Persist Order to MySQL (Status: CONFIRMED)

    Order->>Kafka: Publish Event (OrderCreatedEvent)

    par Async Notification
        Kafka-->>Notify: Consume OrderCreatedEvent
        Notify->>Notify: Send Confirmation Email to User
    end

    Order-->>Gateway: Return Order Confirmation Response
    Gateway-->>User: HTTP 200 OK (Order ID & Invoice Details)
```

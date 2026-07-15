# Microservices Architecture and Service Roles

This document outlines the core responsibilities, technology stacks, and databases for each service in the e-commerce microservices ecosystem, alongside sequence diagrams showing key interaction patterns.

---

## 1. System Topology Overview

```
                        +----------------------+
                        |     User/Client      |
                        +----------+-----------+
                                   |
                                   v  (Port 8080)
                        +----------+-----------+
                        |      API Gateway     | <---> [ Keycloak ] (Port 8087)
                        +----------+-----------+
                                   |
       +---------------------------+---------------------------+
       |                           |                           |
       v  (Port 8081)              v  (Port 8085)              v  (Port 8090)
+------+------+             +------+------+             +------+------+
|   Product   |             |    Order    |             |  Inventory  |
|   Service   |             |   Service   |             |   Service   |
+------+------+             +------+------+             +------+------+
       |                           |                           |
       v                           v                           v
  [ MongoDB ]                  [ MySQL ]                  [ MongoDB ]
  [ Elasticsearch ]
       |
       +---(CDC: Debezium & Kafka)---> [ Elasticsearch ]
```

---

## 2. Infrastructure Services

### Service Registry (Eureka)

- **Port**: `8761`
- **Core Function**: Centralized service registry and discovery server. All application microservices register themselves dynamically on startup. The API Gateway and Feign Clients query Eureka to locate instances and load-balance requests.

### Keycloak SSO Server

- **Port**: `8087` (internal `8080`)
- **Core Function**: Identity Provider (IdP) supporting OpenID Connect (OIDC) and OAuth 2.0. Manages user registration, login sessions, SSO cookies, and role-based permissions (RBAC).

### Message Broker (Apache Kafka & Zookeeper)

- **Port**: `9092`
- **Core Function**: Event-driven asynchronous messaging backbone. Enables services to broadcast state changes (e.g. `OrderCreatedEvent`, `PaymentFailedEvent`) without tight coupling.

### Change Data Capture (Debezium / Kafka Connect)

- **Port**: `8083`
- **Core Function**: Watches the MongoDB oplog for updates in `product-service` and publishes change events to Kafka, syncing changes into Elasticsearch in real-time.

---

## 3. Application Services

### API Gateway (`api-gateway`)

- **Port**: `8080`
- **Core Function**: Single entry point for all client requests. Behaves as an **OAuth2 Resource Server** to locally decode and validate Keycloak JWTs. Custom filter propagates security context headers (`X-User-Username`, `X-User-Roles`) downstream.
- **Tech Stack**: Spring Cloud Gateway, WebFlux (Reactive), Spring Security.

### Product Service (`product-service`)

- **Port**: `8081`
- **Core Function**: Manages products, categories, and inventory items.
- **Storage**: **MongoDB** (for primary operational data) and **Elasticsearch** (for high-performance full-text search).
- **Caching**: **Redis** for fast category and product metadata lookup.

### Inventory Service (`inventory-service`)

- **Port**: `8090`
- **Core Function**: Tracks stock levels for products. Exposes endpoints to check stock, reserve inventory during checkout, or release stock on order failure.
- **Storage**: **MongoDB** (internal database tracking stock units).

### Order Service (`order-service`)

- **Port**: `8085`
- **Core Function**: Coordinates the checkout and order lifecycle.
- **Storage**: **MySQL** (relational database to store structured orders, order items, and payment transactions).
- **Communication**: Orchestrates synchronous calls to `product-service`, `inventory-service`, and `payment-service` via **Spring Cloud OpenFeign**. Publishes transaction notifications to Kafka.

### Payment Service (`payment-service`)

- **Port**: `8082`
- **Core Function**: Processes orders payments. Communicates with external payment processors/gateways.
- **Storage**: None (stateless processor; logs transactions to console or database if needed).

### Notification Service (`notification-service`)

- **Port**: Ephemeral (starts dynamically)
- **Core Function**: Asynchronously listens to Kafka topics for successful payment or order confirmation events and sends emails/SMS notifications to customers.
- **Tech Stack**: Spring Kafka, Java Mail Sender.

### Customer Service (`customer-service`)

- **Core Function**: Handles customer accounts, shipping addresses, and profiles.

### Shared Common Module (`common`)

- **Core Function**: Shared Java library containing global exceptions, validation wrappers, request/response DTOs, and event schemas to avoid code duplication across services.

---

## 4. Key Interactive Workflows & Sequence Diagrams

### End-to-End Checkout and Order Creation Flow

The diagram below illustrates the sequence of interactions that occur when an authenticated customer submits a new order:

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

### Real-Time Search Sync Flow (Change Data Capture)

The diagram below shows how product catalog modifications in MongoDB are synchronized automatically to Elasticsearch:

```mermaid
sequenceDiagram
    autonumber
    actor Admin
    participant Gateway as API Gateway
    participant Product as Product Service
    database Mongo as MongoDB
    participant Debezium as Debezium Connector
    participant Kafka as Kafka Broker
    database ES as Elasticsearch

    Admin->>Gateway: POST /api/products (Authorization: Bearer <AdminToken>)
    Gateway->>Product: Forward Request
    Product->>Mongo: Insert new Product Document
    Mongo-->>Product: Write Acknowledged
    Product-->>Gateway: HTTP 201 Created
    Gateway-->>Admin: Return Response

    Note over Mongo, Debezium: Change Data Capture (CDC)
    Mongo->>Debezium: Stream oplog event (Insert Event)
    Debezium->>Kafka: Publish raw event to Kafka topic: "product-db.products"
    Kafka-->>Debezium: Event indexing consumer reads topic
    Debezium->>ES: Index/Upsert Document in "products" index
    Note over ES: Product is now discoverable via full-text search API!
```

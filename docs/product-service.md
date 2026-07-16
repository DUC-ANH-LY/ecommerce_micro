# Product Service (`product-service`)

The Product Service is responsible for managing the product catalog and category metadata, supporting high-performance searching and retrieval.

---

## Core Functions

1. **Catalog Management**: Exposes REST endpoints to create, read, update, and delete products and categories.
2. **Search Capabilities**: Uses Elasticsearch for powerful full-text search, supporting fuzzy matches, auto-complete, and prefix queries.
3. **Database Storage**: Uses MongoDB for transactional, document-oriented storage.
4. **Caching**: Uses Redis to cache category structures and product details, reducing database load.
5. **Change Data Capture (CDC)**: Integrates with Debezium to stream MongoDB changes directly to Kafka and index them in Elasticsearch.

---

## Technical Specifications

- **Port**: `8081`
- **Tech Stack**: Spring Boot Web, Spring Data MongoDB, Spring Data Elasticsearch, Spring Data Redis.
- **Databases**: MongoDB, Elasticsearch, Redis.

---

## Real-Time Search Sync Flow (CDC)

Below is the interaction flow showing how updates in MongoDB are synchronized to Elasticsearch for searching:

```mermaid
sequenceDiagram
    autonumber
    actor Admin
    participant Gateway as API Gateway
    participant Product as Product Service
    participant Mongo as MongoDB
    participant Debezium as Debezium Connector
    participant Kafka as Kafka Broker
    participant ES as Elasticsearch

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

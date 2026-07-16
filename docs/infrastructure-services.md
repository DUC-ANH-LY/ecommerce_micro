# Infrastructure Services

This document details the utility and infrastructure components that back the e-commerce microservices system.

---

## 1. Keycloak SSO Server

- **Port**: `8087` (External mapping; standard port inside Docker is `8080`)
- **Key Settings**:
  - Console: [http://localhost:8087/admin](http://localhost:8087/admin) (Credentials: `admin`/`admin`)
  - Realm: `ecommerce-realm`
  - Client ID: `ecommerce-client`
- **Purpose**: Identity Provider (IdP) supporting OIDC/OAuth 2.0. Manages credentials, tokens, Single Sign-On, user scopes, and Role-Based Access Control (RBAC).

---

## 2. Apache Kafka & Zookeeper

- **Port**: `9092` (Kafka), `2181` (Zookeeper)
- **Purpose**: Distributed messaging broker. Hosts event topics (e.g. `order-events`, `product-events`) that decoupling services like `order-service` and `notification-service` read/write.

---

## 3. Kafka Connect & Debezium

- **Port**: `8083` (Kafka Connect API)
- **Purpose**: Change Data Capture (CDC) pipeline. Automatically watches the MongoDB oplog in `product-service`, streams changes (insert, update, delete events) into Kafka, and pushes them to Elasticsearch.

---

## 4. Databases & Storage

- **MongoDB** (Port `27017`): Operational database for product-service and inventory-service.
- **MySQL** (Port `3307`): Relational transactional database for order-service.
- **Elasticsearch** (Port `9200`): Logstash and search index storage.
- **Redis** (Port `6379`): Caching database.
- **Kibana** (Port `5601`): Elasticsearch search visualization UI.

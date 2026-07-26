# Microservices System Architecture

This document describes the overall system topology of the e-commerce microservices ecosystem. Use the links below to access detailed, service-specific documentation, technical specifications, and sequence diagrams.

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

## 2. Service Directories & Documentation

Click a service to view its detailed documentation, technical specifications, database setups, and workflows:

### Application Microservices

- 🌐 **[API Gateway (`api-gateway`)](api-gateway.md)**: Entry point for requests, JWT verification, and header propagation.
- 📦 **[Product Service (`product-service`)](product-service.md)**: Product catalog management and Elasticsearch-based search indexing, featuring the **Real-Time CDC Search Sync Flow** diagram.
- 📋 **[Order Service (`order-service`)](order-service.md)**: Checkout pipeline coordination, database updates, and Kafka notifications, featuring the **End-to-End Checkout Flow** sequence diagram.
- 🎒 **[Inventory Service (`inventory-service`)](inventory-service.md)**: Stock reservation, allocation, and tracking.
- 💳 **[Payment Service (`payment-service`)](payment-service.md)**: Transaction charging simulation and resolution.
- ✉️ **[Notification Service (`notification-service`)](notification-service.md)**: Asynchronous consumer for dispatching transaction emails.
- 👤 **[Customer Service (`customer-service`)](customer-service.md)**: User profiles, Keycloak user registration/login proxying, and identity management.
- 🔐 **[Auth Architecture & Flow (`auth-design-flow`)](auth-design-flow.md)**: Detailed Keycloak OAuth2/OIDC SSO, registration flow, JWT verification, and verification steps.
- ⚙️ **[Common Module (`common`)](https://github.com/DUC-ANH-LY/ecommerce_micro/tree/main/common)**: Shared libraries, DTOs, and schemas.

### Infrastructure & Registry

- 🔍 **[Service Discovery Registry (`service-registry`)](service-registry.md)**: Dynamic registration and Eureka-based naming server.
- 🛠️ **[Infrastructure Services](infrastructure-services.md)**: Configuration details for Keycloak, Kafka, Zookeeper, Debezium, MySQL, and MongoDB.

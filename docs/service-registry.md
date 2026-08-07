# Service Registry (`service-registry`)

The Service Registry is the central naming server that enables service discovery across the microservices ecosystem using **Spring Cloud Netflix Eureka**.

---

## Core Functions

1. **Instance Directory**: Maintains a dynamic list of active microservice instances, including their IP addresses and ports.
2. **Heartbeat Checks**: Receives periodic heartbeat pings from registered clients to confirm their health and removes dead instances.
3. **Decoupled Configuration**: Allows the Gateway and OpenFeign clients to resolve microservice locations without needing hardcoded configuration settings.

---

## Technical Specifications

- **Port**: `8761`
- **Tech Stack**: Spring Cloud Netflix Eureka Server
- **Access URL**: [http://localhost:8761](http://localhost:8761) (web dashboard)

---

## How Services Register

Each microservice that needs to be discoverable must do **3 things**:

### 1. Add the Eureka client dependency (`build.gradle`)

```groovy
implementation libs.spring.cloud.starter.netflix.eureka.client
```

### 2. Enable discovery in the main class

```java
@SpringBootApplication
@EnableDiscoveryClient   // activates Eureka client at runtime
public class SomeServiceApplication { ... }
```

### 3. Point to the Eureka server (`application.yml`)

```yaml
eureka:
  client:
    service-url:
      defaultZone: http://localhost:8761/eureka/
  instance:
    prefer-ip-address: true
```

---

## Registered Services

| Service                | Registered with Eureka | Notes                                                    |
| ---------------------- | ---------------------- | -------------------------------------------------------- |
| `api-gateway`          | ✅ Yes                 | Also uses `lb://` to route via Eureka                    |
| `product-service`      | ✅ Yes                 |                                                          |
| `order-service`        | ✅ Yes                 |                                                          |
| `inventory-service`    | ✅ Yes                 |                                                          |
| `customer-service`     | ✅ Yes                 |                                                          |
| `notification-service` | ❌ No                  | Internal only — triggered via Kafka                      |
| `service-registry`     | ❌ No                  | Does not register itself (`register-with-eureka: false`) |

---

## How the API Gateway Uses It

The gateway uses `lb://` (load-balanced) URIs to dynamically resolve service locations from Eureka — no hardcoded IPs or ports needed:

```yaml
# api-gateway/application.yml
spring:
  cloud:
    gateway:
      routes:
        - id: product-service
          uri: lb://product-service # Eureka resolves this at runtime
          predicates:
            - Path=/api/products/**

        - id: order-service
          uri: lb://order-service
          predicates:
            - Path=/api/orders/**

        - id: inventory-service
          uri: lb://inventory-service
          predicates:
            - Path=/api/inventory/**

        - id: customer-service
          uri: lb://customer-service
          predicates:
            - Path=/api/customers/**
```

### Request Flow

```
Client Request
    │
    ▼
API Gateway (:8080)
    │  "Where is product-service?"
    ▼
Service Registry (:8761)  ──→  "It's at 192.168.x.x:8081"
    │
    ▼
API Gateway forwards to product-service
```

---

## Service Registry Configuration

The registry itself does **not** register with Eureka (it is the server):

```yaml
# service-registry/application.yml
eureka:
  server:
    enable-self-preservation: false # remove dead instances immediately
  client:
    register-with-eureka: false # don't register itself
    fetch-registry: false # don't fetch its own registry
```

---

## Startup Order

The service registry **must start first** before any other service, otherwise services will fail to register on boot.

```
1. service-registry  (:8761)   ← must be first
2. All microservices            ← register with Eureka on startup
3. api-gateway       (:8080)   ← can now resolve lb:// routes
```

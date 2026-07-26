# API Gateway Service (`api-gateway`)

The API Gateway is the central entry point for all client requests entering the microservices ecosystem. It handles security, request routing, and load balancing.

---

## Core Functions

1. **Request Routing**: Proxies external client requests to underlying microservices dynamically (`product-service`, `order-service`, `inventory-service`, `customer-service`).
2. **Service Discovery Integration**: Queries Eureka Service Registry (`service-registry`) to resolve destination service instances and load-balance traffic.
3. **OAuth2 Resource Server**: Integrates with Keycloak to validate incoming JWT Bearer tokens locally using cryptographic signature and claim verification.
4. **Security Context Propagation**: Extracts user identity and role information from validated JWTs, injecting them as downstream request headers (`X-User-Id`, `X-User-Username`, `X-User-Roles`).
5. **Rate Limiting**: Enforces request rate limits using a Redis-backed Token Bucket algorithm to protect services from traffic spikes and abuse.

---

## Technical Specifications

- **Port**: `8080`
- **Tech Stack**: Spring Cloud Gateway, Reactive Spring WebFlux, Spring Security OAuth2 Resource Server, Spring Data Redis Reactive.
- **Key Files**:
  - `SecurityConfig.java`: Configures path authorization rules, public permit routes (registration/login), and Keycloak role mapping.
  - `UserHeaderFilter.java`: Injects context headers (`X-User-Id`, `X-User-Username`, `X-User-Roles`) into requests forwarded downstream using a custom request decorator.
  - `RateLimiterConfig.java`: Configures client identity resolution for rate limiting.
  - `application.yml`: Defines routes (`/api/products/**`, `/api/orders/**`, `/api/inventory/**`, `/api/customers/**`, `/api/auth/**`), load-balancing parameters, Keycloak issuer URIs, and rate limiter properties.

---

## Security & Path Authorization Matrix

| Route Path                               | Http Method           | Allowed Roles / Auth   | Target Microservice |
| ---------------------------------------- | --------------------- | ---------------------- | ------------------- |
| `/api/customers/register`                | `POST`                | Public (`permitAll()`) | `customer-service`  |
| `/api/customers/login`                   | `POST`                | Public (`permitAll()`) | `customer-service`  |
| `/api/products/**`, `/api/categories/**` | `GET`                 | Public (`permitAll()`) | `product-service`   |
| `/api/products/**`, `/api/categories/**` | `POST`/`PUT`/`DELETE` | `ADMIN`                | `product-service`   |
| `/api/orders/**`                         | `ANY`                 | `USER`, `ADMIN`        | `order-service`     |
| `/api/customers/**`                      | `ANY`                 | `USER`, `ADMIN`        | `customer-service`  |
| `/api/inventory/**`                      | `ANY`                 | `ADMIN`                | `inventory-service` |

---

## Rate Limiting Configuration

The gateway uses the Spring Cloud Gateway `RequestRateLimiter` filter factory backed by Redis to enforce request rate limits.

### Configuration Properties

Rate limits are configured globally via `default-filters` in `application.yml`:

- **Replenish Rate**: `10` requests/second (token accumulation rate).
- **Burst Capacity**: `20` requests (maximum capacity of the bucket).
- **Requested Tokens**: `1` (token cost per request).
- **Redis Connection**: Connects to the local Redis instance on `localhost:6379`.

---

## How to Verify Gateway Auth & Routing

1. **Verify Public Route (No Token Required)**:

   ```bash
   curl -i http://localhost:8080/api/customers/register
   ```

   _Expected Result_: Returns API handling response or validation error (not `401 Unauthorized`).

2. **Verify Protected Route Rejection (Missing Token)**:

   ```bash
   curl -i http://localhost:8080/api/customers/me
   ```

   _Expected Result_: `HTTP/1.1 401 Unauthorized`.

3. **Verify Header Propagation for Authenticated Requests**:
   Obtain token via `POST http://localhost:8080/api/customers/login`, then send `GET http://localhost:8080/api/customers/me`. Downstream `customer-service` will receive headers `X-User-Id`, `X-User-Username`, `X-User-Roles`.

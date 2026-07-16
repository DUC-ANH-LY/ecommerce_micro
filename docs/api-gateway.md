# API Gateway Service (`api-gateway`)

The API Gateway is the central entry point for all client requests entering the microservices ecosystem. It handles security, request routing, and load balancing.

---

## Core Functions

1. **Request Routing**: Proxies external client requests to underlying microservices dynamically, using routing rules mapped in the configuration.
2. **Service Discovery Integration**: Queries the Eureka Service Registry (`service-registry`) to resolve destination service instances and load-balance traffic.
3. **OAuth2 Resource Server**: Integrates with Keycloak to validate incoming JWT Bearer tokens locally using cryptographic signature and claim verification.
4. **Security Context Propagation**: Extracts user identity and role information from validated JWTs, injecting them as downstream request headers (`X-User-Username`, `X-User-Roles`).
5. **Rate Limiting**: Enforces request rate limits using a Redis-backed Token Bucket algorithm to protect services from traffic spikes and abuse.

---

## Technical Specifications

- **Port**: `8080`
- **Tech Stack**: Spring Cloud Gateway, Reactive Spring WebFlux, Spring Security OAuth2 Resource Server, Spring Data Redis Reactive.
- **Key Files**:
  - `SecurityConfig.java`: Configures path authorization rules and role mapping.
  - `UserHeaderFilter.java`: Injects context headers into requests forwarded downstream using a custom request decorator.
  - `RateLimiterConfig.java`: Configures client identity resolution for rate limiting.
  - `application.yml`: Defines routes, load-balancing parameters, Keycloak issuer URIs, and global rate limiter parameters.

---

## Rate Limiting Configuration

The gateway uses the Spring Cloud Gateway `RequestRateLimiter` filter factory backed by Redis to enforce request rate limits.

### Configuration Properties

Rate limits are configured globally via `default-filters` in `application.yml`:

- **Replenish Rate**: `10` requests/second (token accumulation rate).
- **Burst Capacity**: `20` requests (maximum capacity of the bucket).
- **Requested Tokens**: `1` (token cost per request).
- **Redis Connection**: Connects to the local Redis instance on `localhost:6379`.

### Key Resolution Logic (`RateLimiterConfig.java`)

To apply limits fairly:

1. **Authenticated Users**: Rate limits are tracked per user using their Keycloak preferred username (`user:<username>`).
2. **Anonymous Clients**: Falls back to tracking requests by the remote client IP address (`ip:<ip_address>`).
3. **Fallback**: Defaults to `"anonymous"` if neither is available.

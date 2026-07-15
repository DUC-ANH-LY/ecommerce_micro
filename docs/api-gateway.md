# API Gateway Service (`api-gateway`)

The API Gateway is the central entry point for all client requests entering the microservices ecosystem. It handles security, request routing, and load balancing.

---

## Core Functions

1. **Request Routing**: Proxies external client requests to underlying microservices dynamically, using routing rules mapped in the configuration.
2. **Service Discovery Integration**: Queries the Eureka Service Registry (`service-registry`) to resolve destination service instances and load-balance traffic.
3. **OAuth2 Resource Server**: Integrates with Keycloak to validate incoming JWT Bearer tokens locally using cryptographic signature and claim verification.
4. **Security Context Propagation**: Extracts user identity and role information from validated JWTs, injecting them as downstream request headers (`X-User-Username`, `X-User-Roles`).

---

## Technical Specifications

- **Port**: `8080`
- **Tech Stack**: Spring Cloud Gateway, Reactive Spring WebFlux, Spring Security OAuth2 Resource Server.
- **Key Files**:
  - `SecurityConfig.java`: Configures path authorization rules and role mapping.
  - `UserHeaderFilter.java`: Injects context headers into requests forwarded downstream using a custom request decorator.
  - `application.yml`: Defines routes, load-balancing parameters, and Keycloak issuer URIs.

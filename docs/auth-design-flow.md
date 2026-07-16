# Authentication & Authorization Architecture (OAuth2 / OIDC & Keycloak)

This document describes how authentication, Single Sign-On (SSO), and Role-Based Access Control (RBAC) are designed and enforced across the microservices ecosystem.

---

## Architecture Overview

We use **Keycloak** as a centralized Identity Provider (IdP) supporting OpenID Connect (OIDC) and OAuth 2.0. The **API Gateway** acts as the entry point and behaves as an **OAuth2 Resource Server** to validate tokens and enforce access control policies.

```
       +--------------+
       |  User/Client |
       +-------+------+
               |
               | (1) Requests (with Bearer Token)
               v
       +-------+-----------------------------+
       |               API Gateway           |
       |  - Validates JWT signature locally  | <---> [ Keycloak ] (2) Fetches public keys
       |  - Evaluates Route-level Roles      |       (Port 8087)      for validation (cached)
       |  - Propagates context headers       |
       +-------+-----------------------------+
               |
               | (3) Propagates context:
               |     X-User-Username, X-User-Roles
               v
  +------------+------------+----------------+
  |                         |                |
  v                         v                v
[ product-service ]    [ order-service ]    [ inventory-service ]
(GETs public;          (Requires USER       (Requires ADMIN)
 Mutations: ADMIN)      or ADMIN)
```

---

## Detailed Sequence Flow

The following sequence details how a user authenticates, obtains an access token, and triggers SSO when moving between client applications.

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant AppA as Storefront App
    participant AppB as Admin App
    participant KC as Keycloak (SSO Server)
    participant Gateway as API Gateway
    participant OrderService as Order Service

    Note over User, KC: 1. User logs into Storefront App
    User->>AppA: Click Login
    AppA-->>User: Redirect to Keycloak Login URL
    User->>KC: Enter credentials (username & password)
    KC->>KC: Validate & create SSO Session Cookie in Browser
    KC-->>User: Redirect back to Storefront with Authorization Code
    AppA->>KC: Exchange Code for Access Token
    KC-->>AppA: Return JWT Tokens
    AppA-->>User: Show Logged In Storefront

    Note over User, KC: 2. User visits Admin App (SSO Triggered)
    User->>AppB: Click Login / Visit App
    AppB-->>User: Redirect to Keycloak Login URL
    User->>KC: Send request (Browser automatically attaches Keycloak SSO Cookie)
    Note over KC: Keycloak detects valid active session cookie
    KC-->>User: Redirect back to Admin App with Code (No login screen shown!)
    AppB->>KC: Exchange Code for Access Token
    KC-->>AppB: Return JWT Tokens
    AppB-->>User: Show Logged In Admin Dashboard

    Note over User, AppA: 3. Request Flow & JWT Validation at API Gateway
    AppA->>Gateway: GET /api/orders (Header: Authorization: Bearer <JWT>)
    Note over Gateway: 1. Extract Key ID (kid) & alg from JWT Header
    Note over Gateway: 2. Fetch matching Public Key from cache (fetched from Keycloak JWKS)
    Note over Gateway: 3. Cryptographically verify JWT signature
    Note over Gateway: 4. Validate Claims:<br/>- exp: Current Time < Expiration<br/>- nbf: Current Time >= Not Before<br/>- iss: Issuer matches configured issuer-uri
    Note over Gateway: 5. Map realm_access.roles to Spring Security authorities
    Gateway->>OrderService: Forward Request (Headers: X-User-Username, X-User-Roles)
    OrderService-->>Gateway: Response Data
    Gateway-->>AppA: HTTP 200 OK (Response Payload)
```

---

## OIDC Redirection Details (Where the Login Redirect Happens)

In our architecture, the **API Gateway** acts as a stateless **OAuth2 Resource Server** (rather than a stateful OAuth2 Client).

- If a client makes an unauthenticated request to a protected API endpoint, the Gateway returns **`401 Unauthorized`**.
- It is the responsibility of the **Frontend Client Application** (Storefront App, Admin Dashboard, etc.) to handle authentication and redirect the user's browser to the Keycloak login screen.

### The Redirect Flow

1. **Frontend Initiates Redirect**: When the user clicks "Login" or when the frontend receives a `401` from the Gateway, it redirects the browser to the Keycloak OIDC authorization endpoint:
   ```
   http://localhost:8087/realms/ecommerce-realm/protocol/openid-connect/auth
     ?client_id=ecommerce-client
     &redirect_uri=http://localhost:3000/callback   <-- Your frontend callback URL
     &response_type=code
     &scope=openid profile email
     &state=random_state_string
   ```
2. **User Authentication**: The user enters their credentials (`john_doe` / `password` or `admin_user` / `admin`) directly on the Keycloak-hosted login page.
3. **Redirect back with Authorization Code**: Upon successful login, Keycloak redirects the browser back to the frontend's configured `redirect_uri` with an authorization code in the query parameters:
   ```
   http://localhost:3000/callback?code=AUTH_CODE_HERE&state=random_state_string
   ```
4. **Exchange Code for Tokens**: The frontend application makes a backend POST request to Keycloak's token endpoint to exchange the code for the JWT access token:
   ```bash
   POST http://localhost:8087/realms/ecommerce-realm/protocol/openid-connect/token
   Content-Type: application/x-www-form-urlencoded

   client_id=ecommerce-client
   &grant_type=authorization_code
   &code=AUTH_CODE_HERE
   &redirect_uri=http://localhost:3000/callback
   ```
5. **Request Propagation**: The frontend stores the access token and includes it in the `Authorization: Bearer <token>` header for all future requests to the API Gateway.

---

## Security Best Practices Enforced

1. **Stateless JWTs**: Tokens contain cryptographic signatures, expiration time, and roles. The API Gateway validates tokens mathematically without doing a database lookup or HTTP call to Keycloak for each request.
2. **Local Token Verification**: The API Gateway uses public keys published by Keycloak (`/realms/ecommerce-realm/protocol/openid-connect/certs`) to verify tokens locally. Keys are cached for performance.
3. **Decoupled Downstream Services**: Services (e.g. `order-service`) do not need to contain OAuth2 resource server dependencies or parse JWT signatures. They receive trusted headers (`X-User-Username`, `X-User-Roles`) directly from the API Gateway.
4. **Declarative Route Restrictions**: Route access parameters are configured declaratively in the gateway's `application.yml`, aligning roles (`ROLE_USER`, `ROLE_ADMIN`) directly with routes.
5. **Cross-Device & Browser Limitations**: Sessions are managed via browser cookies. Automatic SSO works only within the same browser instance on a single device. Accessing apps from a new browser or device triggers standard credential verification or modern biometric options (e.g., Passkeys).

---

## Verifying and Testing the Flow

Ensure all services (Keycloak, Eureka, API Gateway, and microservices) are running.

### 1. Acquire Access Tokens

Retrieve token for standard user `john_doe` (roles: `USER`):

```bash
USER_TOKEN=$(curl -s -X POST http://localhost:8087/realms/ecommerce-realm/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=ecommerce-client" \
  -d "username=john_doe" \
  -d "password=password" \
  -d "grant_type=password" | grep -oP '"access_token":"\K[^"]+')

echo "User Token: $USER_TOKEN"
```

Retrieve token for administrative user `admin_user` (roles: `ADMIN`):

```bash
ADMIN_TOKEN=$(curl -s -X POST http://localhost:8087/realms/ecommerce-realm/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=ecommerce-client" \
  -d "username=admin_user" \
  -d "password=admin" \
  -d "grant_type=password" | grep -oP '"access_token":"\K[^"]+')

echo "Admin Token: $ADMIN_TOKEN"
```

### 2. Verify Anonymous Access (Public Routes)

`GET` requests to `/api/products/**` are configured as `permitAll()`. They can be fetched without an authorization header:

```bash
curl -i -X GET http://localhost:8080/api/products
```

_Expected Output_: Returns `200 OK` (or `503 Service Unavailable` if downstream is offline, but never `401` or `403`).

### 3. Verify Authentication Gate (Protected Routes)

Requests to `/api/orders` without any token are rejected:

```bash
curl -i -X GET http://localhost:8080/api/orders
```

_Expected Output_: `HTTP/1.1 401 Unauthorized`

### 4. Verify RBAC Rules (Access Forbidden)

A standard user (`john_doe`) attempting to modify products (requires `ADMIN` role) should be blocked:

```bash
curl -i -X POST http://localhost:8080/api/products \
  -H "Authorization: Bearer $USER_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name": "New Phone", "price": 999.99}'
```

_Expected Output_: `HTTP/1.1 403 Forbidden` with header `WWW-Authenticate: Bearer error="insufficient_scope"`.

### 5. Verify Successful Admin Access & Header Propagation

An administrator (`admin_user`) attempting to modify products passes the gateway's security check:

```bash
curl -i -X POST http://localhost:8080/api/products \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name": "New Phone", "price": 999.99}'
```

_Expected Output_: Bypasses gateway protection (routed downstream, returning `200 OK` or `503 Service Unavailable` depending on service status). Downstream service logs will show the propagated headers `X-User-Username` (`admin_user`) and `X-User-Roles` (`ROLE_ADMIN`).

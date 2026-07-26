# Authentication & Authorization Architecture (OAuth2 / OIDC & Keycloak)

This document describes how authentication, Single Sign-On (SSO), user registration, and Role-Based Access Control (RBAC) are designed and enforced across the microservices ecosystem.

---

## Architecture Overview

We use **Keycloak** as a centralized Identity Provider (IdP) supporting OpenID Connect (OIDC) and OAuth 2.0. The **API Gateway** acts as the entry point and behaves as an **OAuth2 Resource Server** to validate tokens and enforce access control policies. **Customer Service** (`customer-service`) manages user registration, login authentication proxying, and local profile persistence.

```
       +--------------+
       |  User/Client |
       +-------+------+
               |
               | (1) Requests (with Bearer Token or Public Auth Endpoints)
               v
       +-------+-----------------------------+
       |               API Gateway           |
       |  - Validates JWT signature locally  | <---> [ Keycloak ] (2) Fetches JWKS public keys
       |  - Evaluates Route-level Roles      |       (Port 8087)      for validation (cached)
       |  - Propagates context headers       |
       +-------+-----------------------------+
               |
               | (3) Propagates context:
               |     X-User-Id, X-User-Username, X-User-Roles
               v
   +-----------+--------------+-----------------+-------------------+
   |                          |                 |                   |
   v                          v                 v                   v
[ customer-service ]    [ product-service ] [ order-service ]  [ inventory-service ]
(User Registration &    (GETs public;       (Requires USER     (Requires ADMIN)
 Profile Sync in DB)    Mutations: ADMIN)   or ADMIN)
```

---

## Customer Service Registration & Login Flow

```mermaid
sequenceDiagram
    autonumber
    actor User/Client
    participant Gateway as API Gateway
    participant CustomerService as Customer Service
    participant KC as Keycloak (Port 8087)
    participant DB as MySQL (customer_db)

    Note over User/Client, DB: 1. User Registration Flow
    User/Client->>Gateway: POST /api/customers/register (username, email, password, profile info)
    Gateway->>CustomerService: Forward Request (Public Route)
    CustomerService->>KC: Obtain Admin Access Token (admin-cli)
    CustomerService->>KC: POST /admin/realms/ecommerce-realm/users (Create User & Credentials)
    KC-->>CustomerService: 201 Created (Location Header with Keycloak User UUID)
    CustomerService->>DB: Save Customer Profile (id = Keycloak UUID, username, email, names, phone, address)
    CustomerService-->>Gateway: HTTP 201 Created (Customer Profile Payload)
    Gateway-->>User/Client: HTTP 201 Created

    Note over User/Client, DB: 2. User Login Flow
    User/Client->>Gateway: POST /api/customers/login (username, password)
    Gateway->>CustomerService: Forward Request (Public Route)
    CustomerService->>KC: POST /realms/ecommerce-realm/protocol/openid-connect/token (grant_type=password)
    KC-->>CustomerService: HTTP 200 OK (access_token, refresh_token, expires_in)
    CustomerService-->>Gateway: Return JWT Token Response
    Gateway-->>User/Client: HTTP 200 OK (JWT Token Response)

    Note over User/Client, DB: 3. Authenticated Profile Request
    User/Client->>Gateway: GET /api/customers/me (Authorization: Bearer <access_token>)
    Note over Gateway: 1. Verify JWT signature using Keycloak public keys<br/>2. Extract claims (sub, preferred_username, roles)
    Gateway->>CustomerService: Forward Request (Headers: X-User-Id, X-User-Username, X-User-Roles)
    CustomerService->>DB: Query profile by X-User-Username or X-User-Id
    DB-->>CustomerService: Return Customer Record
    CustomerService-->>Gateway: HTTP 200 OK (Customer Profile JSON)
    Gateway-->>User/Client: HTTP 200 OK
```

---

## Security Best Practices Enforced

1. **Stateless JWTs**: Tokens contain cryptographic signatures, expiration time, and roles. The API Gateway validates tokens mathematically without doing a database lookup or HTTP call to Keycloak for each request.
2. **Local Token Verification**: The API Gateway uses public keys published by Keycloak (`/realms/ecommerce-realm/protocol/openid-connect/certs`) to verify tokens locally. Keys are cached for performance.
3. **Decoupled Downstream Services**: Services (e.g. `order-service`, `customer-service`) do not need to parse JWT signatures. They receive trusted context headers (`X-User-Id`, `X-User-Username`, `X-User-Roles`) directly from the API Gateway.
4. **Centralized Identity & Local Profile Synchronization**: Keycloak handles authentication and identity management (`sub` UUID), while `customer-service` persists user profile attributes (`address`, `phoneNumber`, `firstName`, `lastName`) in MySQL `customer_db`.
5. **Declarative Path Restrictions**: Route access parameters are configured declaratively in the gateway's `SecurityConfig.java` and `application.yml`.

---

## Comprehensive Step-by-Step Verification Guide

Ensure Keycloak (port `8087`), API Gateway (port `8080`), Eureka (port `8761`), and `customer-service` (port `8092`) are running.

### Step 1: Register a New User via Customer Service

```bash
curl -i -X POST http://localhost:8080/api/customers/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "john_doe",
    "email": "john@example.com",
    "password": "password123",
    "firstName": "John",
    "lastName": "Doe",
    "phoneNumber": "+1234567890",
    "address": "123 Main Street"
  }'
```

_Expected Output_: `HTTP/1.1 201 Created` with payload:

```json
{
  "id": "e4b2a8d1-...",
  "username": "john_doe",
  "email": "john@example.com",
  "firstName": "John",
  "lastName": "Doe",
  "phoneNumber": "+1234567890",
  "address": "123 Main Street"
}
```

### Step 2: Login and Acquire JWT Access Token

```bash
LOGIN_RESPONSE=$(curl -s -X POST http://localhost:8080/api/customers/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "john_doe",
    "password": "password123"
  }')

ACCESS_TOKEN=$(echo $LOGIN_RESPONSE | grep -oP '"access_token":"\K[^"]+')
echo "User Access Token: $ACCESS_TOKEN"
```

_Expected Output_: Displays non-empty JWT Bearer access token string.

### Step 3: Fetch Current Logged-in User Profile (`/api/customers/me`)

```bash
curl -i -X GET http://localhost:8080/api/customers/me \
  -H "Authorization: Bearer $ACCESS_TOKEN"
```

_Expected Output_: `HTTP/1.1 200 OK` returning John Doe's profile from `customer_db`.

### Step 4: Verify Unauthenticated Request Rejection

```bash
curl -i -X GET http://localhost:8080/api/customers/me
```

_Expected Output_: `HTTP/1.1 401 Unauthorized` from API Gateway.

### Step 5: Verify Role-Based Access Control (RBAC) Rejection

A standard user (`john_doe`, role `USER`) attempting to perform an administrative action (e.g. inventory or product modification):

```bash
curl -i -X POST http://localhost:8080/api/products \
  -H "Authorization: Bearer $ACCESS_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name": "New Product", "price": 99.99}'
```

_Expected Output_: `HTTP/1.1 403 Forbidden`.

# Customer Service (`customer-service`)

The Customer Service is responsible for managing user accounts, registration, authentication proxying to Keycloak, and user profile management (shipping addresses, contact details, and local profile data).

---

## Core Functions

1. **User Registration**:
   - Accepts registration requests (`POST /api/customers/register`).
   - Registers users in Keycloak `ecommerce-realm` via Keycloak's Admin REST API using administrative credentials.
   - Synchronizes and persists the customer profile record locally in MySQL (`customer_db`) mapped to Keycloak's generated User ID (`sub` UUID).

2. **User Authentication (Login)**:
   - Proxies credential authentication requests (`POST /api/customers/login`).
   - Authenticates against Keycloak's OIDC Token Endpoint (`/realms/ecommerce-realm/protocol/openid-connect/token` with `grant_type=password`).
   - Returns JWT access and refresh tokens directly to the client.

3. **Profile Management**:
   - Manages user profiles via authenticated endpoints (`GET /api/customers/me`, `PUT /api/customers/me`).
   - Resolves identity using context headers (`X-User-Username`, `X-User-Id`) propagated from the API Gateway.
   - Allows users to retrieve and update personal details (`firstName`, `lastName`, `phoneNumber`, `address`).

---

## Architecture & Technical Specifications

- **Port**: `8092`
- **Database**: MySQL `customer_db` (Table: `customers`)
- **Tech Stack**: Spring Boot Web, Spring Data JPA, MySQL Driver, Spring Kafka, Lombok.
- **Architecture Pattern**: Hexagonal (Ports & Adapters) + CQRS:
  - **Driving Adapters**: `CustomerController` (REST Controllers).
  - **Application Ports**: `CustomerRepository` (Persistence), `IdentityProviderPort` (Keycloak Integration).
  - **Driven Adapters**: `CustomerRepositoryImpl` (JPA), `KeycloakAdapter` (RestTemplate Keycloak REST client).

---

## Keycloak Integration Details

- **Server URL**: `http://localhost:8087` (or container `http://keycloak:8080`)
- **Realm**: `ecommerce-realm`
- **Client ID**: `ecommerce-client`
- **Configuration (`application.yml`)**:
  ```yaml
  keycloak:
    server-url: http://localhost:8087
    realm: ecommerce-realm
    client-id: ecommerce-client
    admin:
      username: admin
      password: admin
  ```

---

## REST API Endpoints

| Method | Endpoint                  | Access                         | Description                                               |
| ------ | ------------------------- | ------------------------------ | --------------------------------------------------------- |
| `POST` | `/api/customers/register` | Public                         | Register a new user in Keycloak and save profile locally. |
| `POST` | `/api/customers/login`    | Public                         | Authenticate user credentials and return JWT tokens.      |
| `GET`  | `/api/customers/me`       | Authenticated (`USER`/`ADMIN`) | Retrieve current user's profile using gateway headers.    |
| `PUT`  | `/api/customers/me`       | Authenticated (`USER`/`ADMIN`) | Update current user's profile details.                    |
| `GET`  | `/api/customers/{id}`     | Authenticated / Internal       | Get customer profile by Keycloak ID or username.          |

---

## Step-by-Step Verification Guide

Ensure services (Keycloak on `8087`, API Gateway on `8080`, and `customer-service` on `8092`) are running.

### 1. Register a New Customer

```bash
curl -i -X POST http://localhost:8080/api/customers/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "alice_test",
    "email": "alice@example.com",
    "password": "password123",
    "firstName": "Alice",
    "lastName": "Smith",
    "phoneNumber": "+1234567890",
    "address": "123 Market Street"
  }'
```

_Expected Output_: `HTTP/1.1 201 Created` with customer payload containing the Keycloak generated UUID `id`.

### 2. Login to Obtain Access Token

```bash
LOGIN_RESPONSE=$(curl -s -X POST http://localhost:8080/api/customers/login \
  -H "Content-Type: application/json" \
  -d '{
    "username": "alice_test",
    "password": "password123"
  }')

ACCESS_TOKEN=$(echo $LOGIN_RESPONSE | grep -oP '"access_token":"\K[^"]+')
echo "Access Token: $ACCESS_TOKEN"
```

_Expected Output_: Returns `access_token`, `refresh_token`, and `expires_in`.

### 3. Retrieve Current User Profile

```bash
curl -i -X GET http://localhost:8080/api/customers/me \
  -H "Authorization: Bearer $ACCESS_TOKEN"
```

_Expected Output_: `HTTP/1.1 200 OK` returning Alice's profile details from `customer_db`.

### 4. Update Profile Details

```bash
curl -i -X PUT http://localhost:8080/api/customers/me \
  -H "Authorization: Bearer $ACCESS_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "firstName": "Alice",
    "lastName": "Johnson",
    "phoneNumber": "+9876543210",
    "address": "456 Innovation Way"
  }'
```

_Expected Output_: `HTTP/1.1 200 OK` with updated profile.

### 5. Verify Unauthenticated Protection

```bash
curl -i -X GET http://localhost:8080/api/customers/me
```

_Expected Output_: `HTTP/1.1 401 Unauthorized`.

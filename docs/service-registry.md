# Service Registry (`service-registry`)

The Service Registry is the central naming server that enables service discovery across the microservices ecosystem.

---

## Core Functions

1. **Instance Directory**: Maintains a dynamic list of active microservice instances, including their IP addresses and ports.
2. **Heartbeat Checks**: Receives periodic heartbeat pings from registered clients to confirm their health and removes dead instances.
3. **Decoupled Configuration**: Allows the Gateway and OpenFeign clients to resolve microservice locations without needing hardcoded configuration settings.

---

## Technical Specifications

- **Port**: `8761`
- **Tech Stack**: Spring Cloud Netflix Eureka Server.
- **Access URL**: [http://localhost:8761](http://localhost:8761) (web dashboard)

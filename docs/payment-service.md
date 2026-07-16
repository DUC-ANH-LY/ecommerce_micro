# Payment Service (`payment-service`)

The Payment Service is responsible for executing customer transaction requests during checkout.

---

## Core Functions

1. **Payment Capture**: Simulates or connects to external payment providers (like Stripe or PayPal) to verify cards and authorize payments.
2. **Transaction Resolution**: Reports success or failure of charges back to the Order Service.

---

## Technical Specifications

- **Port**: `8082`
- **Tech Stack**: Spring Boot Web.
- **Database**: Stateless (does not manage a direct transactional database).

# Notification Service (`notification-service`)

The Notification Service handles sending user communications asynchronously in response to lifecycle events.

---

## Core Functions

1. **Event Listening**: Consumes event topics (like `OrderCreatedEvent`) from Apache Kafka.
2. **Dispatch Messages**: Sends transactional emails or SMS messages to customers once their order state transitions are finalized (e.g. order confirmation, delivery status).

---

## Technical Specifications

- **Port**: Ephemeral (starts dynamically and doesn't bind a public HTTP port)
- **Tech Stack**: Spring Kafka, Java Mail Sender.
- **Message Consumer**: Listens to Kafka messages.

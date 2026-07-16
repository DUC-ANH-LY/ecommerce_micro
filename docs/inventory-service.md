# Inventory Service (`inventory-service`)

The Inventory Service tracks product stock levels and manages inventory reservations during the order checkout process.

---

## Core Functions

1. **Stock Management**: Maintains current stock counts for all catalog items.
2. **Stock Availability Checking**: Validates whether a specific product quantity is available before completing checkout.
3. **Stock Reservation & Deduction**: Deducts inventory when an order is placed and releases reserved inventory if the payment fails.

---

## Technical Specifications

- **Port**: `8090`
- **Tech Stack**: Spring Boot Web, Spring Data MongoDB.
- **Database**: MongoDB.
- **Key APIs**:
  - `POST /api/inventory/check`: Checks if items are in stock.
  - `POST /api/inventory/deduct`: Reduces inventory counts for products.
  - `POST /api/inventory/release`: Restores inventory counts on cancelled/failed checkouts.

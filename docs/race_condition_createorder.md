# Concurrency Control: Redis Distributed Lock in Order Creation

This document details the design and implementation of a Redis distributed lock inside `inventory-service` to resolve race conditions and prevent over-selling when multiple customers try to purchase the same product concurrently.

---

## 1. The Concurrency Problem

In the legacy implementation, the order creation Saga followed this flow:

1. **Check Inventory**: Verify if stock is available, but do **not** reserve or lock it.
2. **Process Payment**: Charge the customer.
3. **Deduct Inventory**: Subtract stock from the database using a pessimistic lock (`SELECT FOR UPDATE`).

### The Race Condition Scenario

When multiple customers concurrently purchase a product with low stock (e.g. stock = 1):

1. **Both** check stock. Both checks see stock is 1, and both succeed.
2. **Both** proceed to payment, and **both are charged**.
3. **Customer A** deducts stock, reducing stock to 0. Order completes successfully.
4. **Customer B** attempts to deduct stock, finds stock is 0, and fails.
5. **Customer B's order is cancelled**, but they have already paid. This requires a complex and undesirable rollback of the payment transaction.

---

## 2. Solution: Asynchronous Stock Reservation with Redis Distributed Lock (Option B)

To guarantee that no customer is charged for out-of-stock products, we move the stock deduction (reservation) to the very first step (`CheckInventory`) in the Saga, and we guard it with a **Redis Distributed Lock**.

```mermaid
sequenceDiagram
    autonumber
    actor Customer
    participant OrderService as Order Service
    participant Redis as Redis Lock
    participant InvService as Inventory Service
    participant PaymentService as Payment Service

    Customer->>OrderService: POST /api/orders
    OrderService-->>Customer: Order Created (PENDING)
    OrderService->>InvService: Send CheckInventoryCommand via Kafka

    Note over InvService: Check & Reserve Step
    InvService->>Redis: Acquire lock on Product ID(s)
    alt Lock Acquired
        InvService->>InvService: Check stock and deduct in DB
        InvService->>Redis: Release lock
        InvService-->>OrderService: Reply SUCCESS (Stock reserved)
    else Lock Timeout / Failed
        InvService-->>OrderService: Reply FAILED (Out of stock / Busy)
    end

    alt Stock Reserved
        OrderService->>PaymentService: Process Payment
        alt Payment Fails
            PaymentService-->>OrderService: Failed
            OrderService->>OrderService: Cancel Order
            OrderService->>InvService: Send RefundInventoryCommand via Kafka
            InvService->>InvService: Add stock back in DB
        else Payment Succeeds
            PaymentService-->>OrderService: Success
            OrderService->>InvService: Send DeductInventoryCommand (No-op)
            InvService-->>OrderService: Reply SUCCESS
            OrderService->>OrderService: Complete Order
        end
    else Stock Reservation Failed
        OrderService->>OrderService: Cancel Order
    end
```

### Key Components:

1. **Redis Distributed Lock**: Acquired on a per-product basis using a custom AOP aspect (`@DistributedLock`). The lock ensures that only one request can verify and decrement stock for a product at a time.
2. **Immediate Reservation**: Stock is deducted immediately during the check step. Subsequent concurrent checks will correctly see the updated, reduced stock level.
3. **No-op Deduct Step**: The second inventory step (`DeductInventoryCommand`) acts as a no-op since stock was already subtracted. This preserves the existing saga orchestrator flow.
4. **Compensating Rollback**: If payment fails, `order-service` publishes a `RefundInventoryCommand` to Kafka to increment (refund) the stock back in `inventory-service`.

---

## 3. Distributed Lock Implementation Details

The distributed lock is implemented using a custom Spring AOP aspect and `StringRedisTemplate` using the standard `SET NX PX` command:

- **Acquisition**: `redisTemplate.opsForValue().setIfAbsent(lockKey, clientId, Duration.ofMillis(leaseTime))`
- **Release**: Executed atomically via a Lua script to ensure a thread can only release the lock it owns:
  ```lua
  if redis.call("get", KEYS[1]) == ARGV[1] then
      return redis.call("del", KEYS[1])
  else
      return 0
  end
  ```

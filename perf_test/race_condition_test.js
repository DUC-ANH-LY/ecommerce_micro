/*
 * RACE CONDITION LOAD TEST & BEHAVIOR GUIDE
 * -------------------------------------------
 * ARCHITECTURE & SAGA BEHAVIOR:
 * 1. HTTP POST /api/orders receives the order request, registers a PENDING order,
 *    and triggers the inventory check asynchronously over Kafka.
 * 2. `inventory-service` consumes the Kafka command under a Redis Distributed Lock,
 *    ensuring atomic check-and-reserve logic.
 * 3. The 1st request acquires the lock, sees available stock, and reserves it (quantity 1 -> 0).
 * 4. Subsequent requests acquire the lock, see 0 stock, and throw INSUFFICIENT_STOCK.
 * 5. `order-service` receives the failure reply over Kafka and cancels the rejected orders in `order_db`.
 *
 * HOW TO TEST:
 * 1. Set stock to 1 in MySQL database:
 *    docker exec -i product-service-mysql-1 mysql -uroot -proot inventory_db -e "UPDATE inventory SET quantity = 1 WHERE product_id = 'prod0000000000000001';"
 *
 * 2. Monitor Redis Distributed Lock execution in real-time (Optional):
 *    docker exec -it product-service-redis-1 redis-cli MONITOR
 *    Sample Lock Trace:
 *      "SET" "lock:product:prod0000000000000001" "b063d2db..." "EX" "5" "NX"  (Acquire lock)
 *      "EVALSHA" ... "lock:product:prod0000000000000001" "b063d2db..."          (Atomic release via Lua)
 *      "get" "lock:product:prod0000000000000001"
 *      "del" "lock:product:prod0000000000000001"
 *
 * 3. Run k6 load test:
 *    k6 run perf_test/race_condition_test.js
 *
 * 4. Verify final stock in DB (Must be 0, never negative):
 *    docker exec -i product-service-mysql-1 mysql -uroot -proot inventory_db -e "SELECT product_id, quantity FROM inventory WHERE product_id = 'prod0000000000000001';"
 *
 * 5. Verify Saga background cancellations in Order DB:
 *    docker exec -i product-service-mysql-1 mysql -uroot -proot order_db -e "SELECT status, count(*) FROM orders GROUP BY status;"
 */

import http from 'k6/http';
import { check } from 'k6';

export const options = {
  vus: 20,
  iterations: 20,
};

export default function () {
  const url = 'http://localhost:8085/api/orders';

  const payload = JSON.stringify({
    customerId: 'customer_12345',
    items: [{ productId: 'prod0000000000000001', quantity: 1 }],
  });

  const params = {
    headers: { 'Content-Type': 'application/json' },
  };

  const res = http.post(url, payload, params);
  check(res, { 'is status 200/201': (r) => r.status === 200 || r.status === 201 });
}

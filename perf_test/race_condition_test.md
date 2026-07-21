# K6 Load Test: Race Condition & Distributed Lock Verification

This test simulates **20 concurrent virtual users (VUs)** attempting to purchase the exact same product at the exact same moment to verify that the Redis distributed lock prevents over-selling.

---

## 1. Prerequisites

1. **Start microservices ecosystem**:
   ```bash
   docker compose -f docker/docker.dev.yml up -d
   ```
2. **Install k6** (if not installed):
   - Ubuntu/Debian: `sudo apt-get install k6`
   - macOS: `brew install k6`

3. **Set Initial Product Stock**:
   Reset stock for `PROD-100` to **5 items** in MySQL (`inventory_db`):
   ```sql
   UPDATE inventories SET quantity = 5 WHERE product_id = 'PROD-100';
   ```

---

## 2. Running the Test

Run the k6 load test script:

```bash
k6 run perf_test/race_condition_test.js
```

### Optional Environment Variables:

- `TARGET_URL`: API Gateway URL (default: `http://localhost:8080/api/orders`)
- `PRODUCT_ID`: Product to test against (default: `PROD-100`)
- `AUTH_TOKEN`: JWT Bearer token if auth is enabled

Example with environment variables:

```bash
k6 run -e PRODUCT_ID=PROD-100 -e AUTH_TOKEN="your_jwt_token_here" perf_test/race_condition_test.js
```

---

## 3. Expected Test Results

1. **K6 Summary**:
   - `successful_orders`: **5**
   - `failed_orders`: **15**
2. **Database Verification**:
   ```sql
   SELECT quantity FROM inventories WHERE product_id = 'PROD-100';
   ```
   **Expected Stock**: `0` (Stock reached zero cleanly without negative quantities or over-selling).

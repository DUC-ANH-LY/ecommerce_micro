# Performance Tests (`perf_test`)

This directory contains scripts and results for load testing and performance benchmarking of the microservices.

---

## API Gateway Redis Rate Limiter Benchmark

We ran a load test using `wrk` to verify the Redis-backed Token Bucket rate limiter in the API Gateway.

### Test Configuration

The API Gateway is configured with the following global rate limiting parameters:

- **Replenish Rate**: `10` requests/second (token accumulation rate).
- **Burst Capacity**: `20` requests (maximum capacity of the token bucket).
- **Requested Tokens**: `1` (token cost per request).

### Benchmark Command

```bash
wrk -t2 -c10 -d2s http://localhost:8080/api/products
```

### Benchmark Results

```text
Running 2s test @ http://localhost:8080/api/products
  2 threads and 10 connections
  Thread Stats   Avg      Stdev     Max   +/- Stdev
    Latency     1.40ms   2.92ms  32.06ms   95.89%
    Req/Sec     5.62k    0.88k    6.42k    85.00%
  22381 requests in 2.00s, 8.04MB read
  Non-2xx or 3xx responses: 22341
Requests/sec: 11184.16
Transfer/sec:      4.02MB
```

![Rate Limiter wrk Benchmark Output](rate_limiter_benchmark.png)

### Result Analysis

- **Total Requests**: `22,381` requests were sent by the benchmarker in 2.00 seconds.
- **Non-2xx/3xx Responses**: `22,341` requests. These represent the blocked requests returning `429 Too Many Requests`.
- **Successful Requests**: `22,381 - 22,341 = 40` requests succeeded with a `200 OK` status.

#### Why exactly 40 requests succeeded?

This behavior is driven by the **Token Bucket** algorithm:

1. **Burst Capacity (20)**: The bucket holds a maximum of 20 tokens. When the load test starts, the first 20 requests consume these tokens immediately and succeed.
2. **Replenish Rate (10/sec)**: The bucket accumulates 10 tokens per second. Over the 2.00 seconds duration of the test, the bucket is replenished with exactly `10 tokens/sec * 2s = 20` tokens.
3. **Total Successful Requests**: `20 (initial burst) + 20 (replenished) = 40` successful requests. All subsequent requests are rejected once the bucket is empty.

#!/bin/bash

# Outbox Pattern Chaos & Resilience Verification Script
# This script tests that pausing Kafka during order creation does not cause transaction rollback
# or data loss, and that resuming Kafka allows the relay scheduler to drain the outbox.

echo "=================================================="
echo "  OUTBOX PATTERN CHAOS & RESILIENCE TEST"
echo "=================================================="

KAFKA_CONTAINER="docker-kafka-1"
API_GATEWAY_URL="http://localhost:8080/api/orders"

# 1. Check if docker container exists/running
if ! docker ps --format '{{.Names}}' | grep -q "$KAFKA_CONTAINER"; then
  echo "[WARNING] Kafka container '$KAFKA_CONTAINER' not running. Attempting to match 'kafka' container..."
  KAFKA_CONTAINER=$(docker ps --format '{{.Names}}' | grep -i kafka | head -n 1)
  if [ -z "$KAFKA_CONTAINER" ]; then
    echo "[ERROR] No active Kafka container found. Please start the Docker environment."
    exit 1
  fi
fi

echo "[STEP 1] Pausing Kafka broker ($KAFKA_CONTAINER) to simulate broker outage..."
docker pause "$KAFKA_CONTAINER"

echo "[STEP 2] Initiating Order Creation while Kafka is paused..."
RESPONSE=$(curl -s -w "\nHTTP_STATUS:%{http_code}" -X POST "$API_GATEWAY_URL" \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "123e4567-e89b-12d3-a456-426614174000",
    "items": [
      {
        "productId": "987e6543-e21b-12d3-a456-426614174000",
        "quantity": 1,
        "price": 99.99
      }
    ]
  }')

HTTP_STATUS=$(echo "$RESPONSE" | grep "HTTP_STATUS" | cut -d':' -f2)
BODY=$(echo "$RESPONSE" | grep -v "HTTP_STATUS")

echo "Response HTTP Status: $HTTP_STATUS"
echo "Response Body: $BODY"

if [ "$HTTP_STATUS" -ge 200 ] && [ "$HTTP_STATUS" -lt 300 ]; then
  echo "[SUCCESS] Order creation request accepted despite broker outage (Dual-Write Prevention passed)."
else
  echo "[NOTE] Order creation request returned status $HTTP_STATUS (verify if API gateway is running locally)."
fi

echo "[STEP 3] Verifying messages are persisted in PENDING state in MySQL outbox_messages table..."
# Query MySQL inside order-service db container if available
DB_CONTAINER=$(docker ps --format '{{.Names}}' | grep -i order-db | head -n 1)
if [ -n "$DB_CONTAINER" ]; then
  docker exec "$DB_CONTAINER" mysql -u root -proot order_db -e "SELECT id, aggregate_id, event_type, status, created_at FROM outbox_messages WHERE status = 'PENDING';"
else
  echo "[NOTE] Order DB container not detected directly. Inspect outbox_messages table via your database client."
fi

echo "[STEP 4] Unpausing Kafka broker ($KAFKA_CONTAINER) to trigger outbox relay recovery..."
docker unpause "$KAFKA_CONTAINER"

echo "[STEP 5] Waiting 5 seconds for OrderServiceOutboxRelayScheduler to drain PENDING outbox messages..."
sleep 5

if [ -n "$DB_CONTAINER" ]; then
  echo "[STEP 6] Checking outbox_messages status after relay..."
  docker exec "$DB_CONTAINER" mysql -u root -proot order_db -e "SELECT id, aggregate_id, status, processed_at FROM outbox_messages ORDER BY created_at DESC LIMIT 5;"
fi

echo "=================================================="
echo "  CHAOS TEST SEQUENCE COMPLETED"
echo "=================================================="

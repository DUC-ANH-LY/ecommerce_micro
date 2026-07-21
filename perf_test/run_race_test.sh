#!/bin/bash

PRODUCT_ID="prod0000000000000001"
INITIAL_STOCK=1

echo "=========================================================="
echo " 1. Resetting Stock to $INITIAL_STOCK in inventory_db..."
echo "=========================================================="
docker exec -i product-service-mysql-1 mysql -uroot -proot inventory_db -e "UPDATE inventory SET quantity = $INITIAL_STOCK WHERE product_id = '$PRODUCT_ID';"

echo ""
echo "=========================================================="
echo " 2. Running k6 Load Test (20 Concurrent Order Requests)..."
echo "=========================================================="
k6 run perf_test/race_condition_test.js

echo ""
echo "=========================================================="
echo " 3. Waiting 3 seconds for asynchronous Saga to complete..."
echo "=========================================================="
sleep 3

echo ""
echo "=========================================================="
echo " 4. VERIFICATION RESULTS"
echo "=========================================================="
echo "-> Stock Remaining in inventory_db (Expected: 0):"
docker exec -i product-service-mysql-1 mysql -uroot -proot inventory_db -e "SELECT product_id, quantity FROM inventory WHERE product_id = '$PRODUCT_ID';"

echo ""
echo "-> Order Status Summary in order_db (Expected: 1 Success, others CANCELLED):"
docker exec -i product-service-mysql-1 mysql -uroot -proot order_db -e "SELECT status, count(*) AS total_orders FROM orders GROUP BY status;"

echo "=========================================================="

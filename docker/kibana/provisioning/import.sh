#!/bin/sh
echo "Waiting for Kibana to be ready..."
until curl -s http://kibana:5601/api/status | grep -q "available"; do
  sleep 5
done

echo "Importing Kibana Data Views from data_views.ndjson..."
curl -s -X POST "http://kibana:5601/api/saved_objects/_import?overwrite=true" \
  -H "kbn-xsrf: true" \
  --form file=@/usr/share/kibana/config/provisioning/data_views.ndjson

echo ""
echo "Creating per-service Data Views via API..."

create_data_view() {
  ID=$1
  TITLE=$2
  NAME=$3
  curl -s -X POST "http://kibana:5601/api/data_views/data_view" \
    -H "kbn-xsrf: true" \
    -H "Content-Type: application/json" \
    -d "{
      \"data_view\": {
        \"id\": \"${ID}\",
        \"title\": \"${TITLE}\",
        \"name\": \"${NAME}\",
        \"timeFieldName\": \"@timestamp\"
      },
      \"override\": true
    }"
  echo ""
}

create_data_view "all-services-logs"           "*-logs-*"                       "📝 All Services Logs"
create_data_view "api-gateway-logs"            "api-gateway-logs-*"             "🌐 API Gateway Logs"
create_data_view "customer-service-logs"       "customer-service-logs-*"        "👤 Customer Service Logs"
create_data_view "order-service-logs"          "order-service-logs-*"           "🛒 Order Service Logs"
create_data_view "payment-service-logs"        "payment-service-logs-*"         "💳 Payment Service Logs"
create_data_view "product-service-logs"        "product-service-logs-*"         "📦 Product Service Logs"
create_data_view "inventory-service-logs"      "inventory-service-logs-*"       "🏭 Inventory Service Logs"
create_data_view "notification-service-logs"   "notification-service-logs-*"    "🔔 Notification Service Logs"

echo ""
echo "Setting default Data View to All Services Logs..."
curl -s -X POST "http://kibana:5601/api/saved_objects/config/8.10.2" \
  -H "kbn-xsrf: true" \
  -H "Content-Type: application/json" \
  -d '{"attributes": {"defaultIndex": "all-services-logs"}}'

echo ""
echo "✅ Kibana Data Views Provisioned Successfully!"

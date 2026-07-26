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
echo "Setting default Data View in Kibana..."
curl -s -X POST "http://kibana:5601/api/saved_objects/config/8.10.2" \
  -H "kbn-xsrf: true" \
  -H "Content-Type: application/json" \
  -d '{"attributes": {"defaultIndex": "microservices-logs-view"}}'

echo ""
echo "✅ Kibana Data Views Provisioned Successfully!"

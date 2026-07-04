#!/bin/bash

# Wait for Kafka Connect to be ready
echo "Waiting for Kafka Connect to start listening on localhost:8083..."
while [ $(curl -s -o /dev/null -w %{http_code} http://localhost:8083/connectors) -ne 200 ] ; do
  echo -e "\tKafka Connect is not yet ready, waiting..."
  sleep 5
done
echo -e "\nKafka Connect is ready!"

# Clean up existing connectors to prevent 409 Conflict
echo "Cleaning up existing connectors..."
curl -s -X DELETE localhost:8083/connectors/mongodb-source-connector-v2 > /dev/null
curl -s -X DELETE localhost:8083/connectors/elasticsearch-sink-connector-v3 > /dev/null
sleep 2

# Register Debezium MongoDB Source Connector
echo "Registering Debezium MongoDB Source Connector..."
curl -i -X POST -H "Accept:application/json" -H "Content-Type:application/json" localhost:8083/connectors -d '{
  "name": "mongodb-source-connector-v2",
  "config": {
    "connector.class": "io.debezium.connector.mongodb.MongoDbConnector",
    "tasks.max": "1",
    "mongodb.connection.string": "mongodb://mongodb:27017/?replicaSet=rs0",
    "topic.prefix": "rs0",
    "database.include.list": "product_db",
    "collection.include.list": "product_db.products,product_db.categories",
    
    "transforms": "routeRecords,extractState",
    "transforms.routeRecords.type": "org.apache.kafka.connect.transforms.RegexRouter",
    "transforms.routeRecords.regex": "rs0\\.product_db\\.(.*)",
    "transforms.routeRecords.replacement": "$1",
    
    "transforms.extractState.type": "io.debezium.connector.mongodb.transforms.ExtractNewDocumentState",
    "transforms.extractState.drop.tombstones": "false",
    "transforms.extractState.delete.handling.mode": "none"
  }
}'

echo -e "\n\nRegistering Elasticsearch Sink Connector..."
# Register Elasticsearch Sink Connector
curl -i -X POST -H "Accept:application/json" -H "Content-Type:application/json" localhost:8083/connectors -d '{
  "name": "elasticsearch-sink-connector-v3",
  "config": {
    "connector.class": "io.confluent.connect.elasticsearch.ElasticsearchSinkConnector",
    "tasks.max": "1",
    "topics": "products,categories",
    "key.ignore": "false",
    "connection.url": "http://elasticsearch:9200",
    "type.name": "_doc",
    
    "behavior.on.null.values": "DELETE",
    "drop.invalid.message": "true",
    
    "document.id.strategy": "io.confluent.connect.elasticsearch.key.StringKeyDocumentIdStrategy",

    "errors.tolerance": "all",
    "errors.deadletterqueue.topic.name": "kafka-cdc-error",
    "errors.deadletterqueue.topic.replication.factor": "1",
    "errors.deadletterqueue.context.headers.enable": "true",
    "errors.log.enable": "true",
    "errors.log.include.messages": "true",
    "errors.retry.timeout": "60000",
    "errors.retry.delay.max.ms": "5000",

    "transforms": "extractKey,renameId,dropClass",
    "transforms.extractKey.type": "org.apache.kafka.connect.transforms.ExtractField$Key",
    "transforms.extractKey.field": "id",
    "transforms.renameId.type": "org.apache.kafka.connect.transforms.ReplaceField$Value",
    "transforms.renameId.renames": "_id:id",
    "transforms.dropClass.type": "org.apache.kafka.connect.transforms.ReplaceField$Value",
    "transforms.dropClass.exclude": "_class"
  }
}'

echo -e "\n\nConnectors registered successfully."

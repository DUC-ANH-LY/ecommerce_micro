#!/bin/bash

# Color configuration
GREEN='\033[0;32m'
BLUE='\033[0;34m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
NC='\033[0m' # No Color

echo -e "${BLUE}=== E-Commerce Microservices Startup Script ===${NC}"

# Check for Docker dependencies
echo -e "${YELLOW}Checking docker dependencies...${NC}"
DEPENDENCY_RUNNING=true

# Check if MongoDB is running on port 27017 and MySQL on port 3307
if ! nc -z localhost 27017 >/dev/null 2>&1 || ! nc -z localhost 3307 >/dev/null 2>&1; then
    DEPENDENCY_RUNNING=false
fi

if [ "$DEPENDENCY_RUNNING" = false ]; then
    echo -e "${YELLOW}Docker dependencies (MongoDB, MySQL, Redis, Elasticsearch, Kafka) do not seem to be running.${NC}"
    read -p "Would you like to start them using docker-compose? (y/N): " confirm
    if [[ $confirm == [yY] || $confirm == [yY][eE][sS] ]]; then
        echo -e "${BLUE}Starting docker-compose services...${NC}"
        docker compose -f docker/docker-compose.yml up -d
        echo -e "${YELLOW}Waiting for MongoDB to be ready...${NC}"
        until nc -z localhost 27017 >/dev/null 2>&1; do
            sleep 1
        done
        echo -e "${GREEN}MongoDB is ready!${NC}"

        echo -e "${YELLOW}Waiting for MySQL to be ready...${NC}"
        until nc -z localhost 3307 >/dev/null 2>&1; do
            sleep 1
        done
        echo -e "${GREEN}MySQL is ready!${NC}"
    else
        echo -e "${RED}Proceeding without starting docker-compose. Services might fail if dependencies are missing.${NC}"
    fi
else
    echo -e "${GREEN}Docker dependencies are already running!${NC}"
fi

# Function to handle shutdown of background processes
cleanup() {
    echo -e "\n${RED}Shutting down all Spring Boot services...${NC}"
    # Kill all background jobs of this shell
    kill $(jobs -p) 2>/dev/null
    echo -e "${GREEN}Cleanup finished.${NC}"
    exit
}

# Trap Ctrl+C (SIGINT) and SIGTERM to clean up background processes
trap cleanup SIGINT SIGTERM

# Drop/kill any processes listening on the service ports
echo -e "${YELLOW}Cleaning up any existing services running on ports (8761, 8080, 8090, 8081, 8085, 8091, 8092, 8093)...${NC}"
for PORT in 8761 8080 8090 8081 8085 8091 8092 8093; do
    PID=$(lsof -t -i:$PORT 2>/dev/null)
    if [ ! -z "$PID" ]; then
        echo -e "${RED}Killing process $PID on port $PORT...${NC}"
        kill -9 $PID 2>/dev/null
    fi
done

echo -e "${BLUE}Starting Service Registry (Port 8761) in the background...${NC}"
(cd service-registry && ./gradlew bootRun) &
PID_REGISTRY=$!

echo -e "${YELLOW}Waiting for Service Registry to be ready...${NC}"
until nc -z localhost 8761 >/dev/null 2>&1; do
    sleep 2
done
echo -e "${GREEN}Service Registry is ready!${NC}"

echo -e "${BLUE}Starting API Gateway (Port 8080) in the background...${NC}"
(cd api-gateway && ./gradlew bootRun) &
PID_GATEWAY=$!

echo -e "${BLUE}Starting Inventory Service (Port 8090) in the background...${NC}"
(cd inventory-service && ./gradlew bootRun) &
PID_INVENTORY=$!

echo -e "${BLUE}Starting Product Service (Port 8081) in the background...${NC}"
(cd product-service && ./gradlew bootRun) &
PID_PRODUCT=$!

echo -e "${BLUE}Starting Order Service (Port 8085) in the background...${NC}"
(cd order-service && ./gradlew bootRun) &
PID_ORDER=$!

echo -e "${BLUE}Starting Payment Service (Port 8091) in the background...${NC}"
(cd payment-service && ./gradlew bootRun) &
PID_PAYMENT=$!

echo -e "${BLUE}Starting Customer Service (Port 8092) in the background...${NC}"
(cd customer-service && ./gradlew bootRun) &
PID_CUSTOMER=$!

echo -e "${BLUE}Starting Notification Service (Port 8093) in the background...${NC}"
(cd notification-service && ./gradlew bootRun) &
PID_NOTIFICATION=$!

echo -e "${GREEN}All services are starting up! Press Ctrl+C to stop them.${NC}"

# Wait for all background jobs to complete
wait

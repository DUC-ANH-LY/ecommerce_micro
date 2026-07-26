# Observability Plan for E-commerce Microservices

This document outlines the plan to implement a comprehensive observability stack (Monitoring, Centralized Logging, and Distributed Tracing) for the e-commerce microservices system.

## 1. Overview of the Observability Stack

Based on the project requirements and existing infrastructure, the following stack is chosen:

- **Distributed Tracing**: **Zipkin** (with Micrometer Tracing/OpenTelemetry bridge).
- **Centralized Logging**: **ELK Stack** (Elasticsearch, Logstash, Kibana) utilizing the existing Docker infrastructure.
- **Monitoring, Metrics & Alerting**: **Prometheus** (metrics scraping/storage) and **Grafana** (dashboard visualization & alerting via UI). **Micrometer** will be used as the metrics facade for Spring Boot.

---

## 2. Distributed Tracing (Zipkin)

Distributed tracing allows us to track a single request as it propagates through multiple microservices (e.g., `api-gateway` -> `order-service` -> `inventory-service`).

### 2.1 Implementation Steps

1.  **Add Dependencies**: Add Micrometer Tracing and Zipkin reporter dependencies to each microservice (or the `common` module).
    ```gradle
    implementation 'io.micrometer:micrometer-tracing-bridge-otel' // or brave
    implementation 'io.zipkin.reporter2:zipkin-reporter-brave'
    ```
2.  **Configuration**: Update `application.yml` in each service to enable tracing and configure the Zipkin endpoint.
    ```yaml
    management:
      tracing:
        sampling:
          probability: 1.0 # 100% sampling for dev, reduce in production
      zipkin:
        tracing:
          endpoint: 'http://zipkin:9411/api/v2/spans'
    ```
3.  **Infrastructure**: Ensure the Zipkin container is running and accessible to the microservices.

---

## 3. Centralized Logging (ELK Stack)

Centralized logging aggregates logs from all microservices into a single searchable interface in Kibana.

### 3.1 Implementation Steps

1.  **Log Format**: Configure Logback (`logback-spring.xml`) in each microservice to output logs in JSON format for easier parsing by Logstash. Include `traceId` and `spanId` (MDC context) automatically injected by Micrometer Tracing to correlate logs with Zipkin traces.
2.  **Log Collection (Logstash)**:
    - Configure Logstash pipelines (`logstash.conf`) to read the Docker container logs or receive logs directly via a TCP/UDP appender from the Spring Boot services.
    - Parse and enrich the JSON logs before forwarding them to Elasticsearch.
3.  **Log Storage & Visualization (Elasticsearch & Kibana)**:
    - Ensure Elasticsearch is healthy and receiving data from Logstash.
    - Set up Index Patterns in Kibana to view and filter the aggregated logs.

---

## 4. Monitoring, Metrics, and Alerting (Prometheus & Grafana)

Monitoring provides real-time insights into system health, JVM metrics, HTTP request rates, and custom business metrics. **Yes, this stack includes alerting!**

### 4.1 Alerting Capabilities

- **Grafana Alerting (Chosen Solution)**: Alert rules will be configured directly in the **Grafana UI** based on dashboard panels (e.g., alert if the error rate goes above 5% or if CPU usage exceeds 80%). This provides a visual and intuitive way to manage alerts without needing additional YAML configuration files. Grafana will handle sending notifications to channels like Slack, Email, Discord, or PagerDuty.

### 4.2 Implementation Steps

1.  **Expose Endpoints**: Add Spring Boot Actuator and Micrometer Prometheus registry to each microservice.
    ```gradle
    implementation 'org.springframework.boot:spring-boot-starter-actuator'
    implementation 'io.micrometer:micrometer-registry-prometheus'
    ```
2.  **Configuration**: Expose the Prometheus actuator endpoint in `application.yml`.
    ```yaml
    management:
      endpoints:
        web:
          exposure:
            include: health, info, prometheus
      metrics:
        tags:
          application: ${spring.application.name}
    ```
3.  **Infrastructure**:
    - Configure `prometheus.yml` to scrape metrics from the API Gateway, Service Registry, and all domain services via `/actuator/prometheus`.
    - Configure Grafana data sources to point to Prometheus.
    - Import Spring Boot observability dashboards into Grafana and set up **Alert Rules**.

---

## 5. Phased Rollout Plan

- **Phase 1: Infrastructure Validation**
  - Verify the existing ELK stack in Docker is running correctly.
  - Ensure Zipkin, Prometheus, and Grafana are added to `docker/docker-compose.yml` (if not already there) and are functioning.
- **Phase 2: Common Library Updates**
  - Add required dependencies for Actuator, Micrometer, and Zipkin to the central configuration.
  - Set up base `logback-spring.xml` containing JSON formatting and tracing layout patterns.
- **Phase 3: Service-by-Service Integration**
  - Start with `api-gateway` and `order-service` to demonstrate end-to-end Zipkin tracing and Kibana log correlation.
  - Roll out changes to `product-service`, `inventory-service`, `payment-service`, `customer-service`, and `notification-service`.
- **Phase 4: Dashboards & Alerting**
  - Import Spring Boot dashboards into Grafana.
  - **Configure critical alerts**: Set up notifications using standardized rich markdown formats (`🚨 Service Down`, `✅ Service Recovered`, `🔥 High CPU Usage`, `🧠 High Memory Usage`) provisioned in `docker/grafana/provisioning/alerting/`.

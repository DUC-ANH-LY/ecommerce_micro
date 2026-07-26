# Observability Guide

This document outlines the observability stack implemented for the e-commerce microservices, how it works, and how to operate it.

## Overview

The microservices architecture is instrumented with a complete observability suite:

- **Distributed Tracing**: Zipkin and Micrometer Tracing (Brave).
- **Metrics & Monitoring**: Prometheus (Scraping & Storage) and Grafana (Dashboard Visualization and Alerting).
- **Centralized Logging**: ELK Stack (Existing infrastructure; tracing correlates natively via MDC context `traceId`).

## How to Start the Infrastructure

The infrastructure components are containerized and orchestrated via Docker Compose.
To start the observability stack (assuming you are in the `docker` directory):

```bash
docker-compose up -d zipkin prometheus grafana
```

### Accessing the UIs

Once the containers are running and your Spring Boot microservices are started locally, you can access the following interfaces:

1.  **Zipkin (Distributed Tracing)**: [http://localhost:9411](http://localhost:9411)
    - _Purpose_: Visualize the request flow across multiple microservices. Trace how a single HTTP request enters the `api-gateway` and routes through downstream services like `order-service` or `inventory-service`.
2.  **Prometheus (Metrics Storage & Querying)**: [http://localhost:9090](http://localhost:9090)
    - _Purpose_: View the raw metrics exposed by the microservices (e.g., HTTP request durations, JVM memory usage). You can check if the services are correctly being scraped under **Status -> Targets**.
3.  **Grafana (Dashboards & Alerts)**: [http://localhost:3000](http://localhost:3000)
    - _Purpose_: Create visual dashboards and configure alerts.
    - _Default Credentials_: `admin` / `admin`
    - _Setup_: Add Prometheus as a Data Source (URL: `http://prometheus:9090`). You can import community Spring Boot observability dashboards (like Dashboard ID: `19004` or `4701`).
4.  **Kibana (Centralized Logging & Data Views)**: [http://localhost:5601](http://localhost:5601)
    - _Purpose_: Search, filter, and correlate structured logs across all microservices, as well as inspect Elasticsearch search indices.
    - _Predefined Data Views_: When started via Docker Compose, the `kibana-init` service automatically imports the declarative Saved Object definitions from `docker/kibana/provisioning/data_views.ndjson` via Kibana's Saved Objects API. This provisions three pre-configured Data Views: **📝 Centralized Microservice Logs** (`*-logs-*`), **🛍️ Products Index** (`products*`), and **📁 Categories Index** (`categories*`).

## Microservice Instrumentation

Every microservice (e.g., `api-gateway`, `product-service`) has been instrumented with the following:

1.  **Dependencies**: Added to `build.gradle`
    - `spring-boot-starter-actuator`: Exposes health and metrics.
    - `micrometer-registry-prometheus`: Formats metrics for Prometheus.
    - `micrometer-tracing-bridge-brave`: Instruments code to generate trace IDs.
    - `zipkin-reporter-brave`: Sends the trace data asynchronously to the Zipkin server.
2.  **Configuration**: Added to `application.yml`
    - The actuator endpoints (`health`, `info`, `prometheus`) are exposed.
    - Tracing is enabled with a 100% sampling rate (`probability: 1.0`). In production, this should be reduced to avoid overhead.
    - The Zipkin server endpoint is statically configured.

## Logging Correlation

Spring Boot 3 + Micrometer Tracing automatically injects `traceId` and `spanId` into your logs via MDC (Mapped Diagnostic Context). If you view your console logs (or Kibana logs), you will notice the trace IDs brackets in standard loglines (e.g., `[order-service, 64a8c92a95c93c12, 64a8c92a95c93c12]`).

You can copy a `traceId` from an error log in Kibana and paste it directly into Zipkin to see the full lifecycle of the failing request.

## Alerting

Alerting is natively managed through **Grafana Alerting** with pre-configured rules, custom notification templates, and contact points.

### Standard Notification Formats

Our alerts are standardized with rich, emoji-based markdown templates for instant clarity during incidents:

#### 🚨 Service Down

```markdown
🚨 _SERVICE DOWN_

🔴 Severity: Critical
📦 Service: order-service
🌍 Environment: Production
🖥️ Host: node-01
📍 Region: ap-southeast-1

Status: DOWN
Started: 2026-07-26 10:15 UTC

Possible Impact
• API unavailable
• Requests failing
• Customer checkout interrupted

Quick Links
📊 Grafana: https://grafana.company.com/d/service
📄 Logs: https://kibana.company.com
🔍 Traces: https://jaeger.company.com

@backend-oncall
```

#### ✅ Service Recovered

```markdown
✅ _SERVICE RECOVERED_

🟢 Severity: Info
📦 Service: order-service
🌍 Environment: Production
🖥️ Host: node-01

Status: UP
Recovered At: 2026-07-26 10:25 UTC
Downtime: 10 minutes

Current Health
✔ CPU: 31%
✔ Memory: 48%
✔ Response Time: 58 ms

Good job team 🎉
```

#### 🔥 High CPU Usage

```markdown
🔥 _HIGH CPU USAGE_

🟠 Severity: Warning

📦 Service: payment-service
🌍 Environment: Production
🖥️ Host: node-03

CPU Usage
Current: 94%
Threshold: 90%

Memory
Current: 62%

Top Endpoint
POST /payments

Recommendations
• Check traffic spike
• Review recent deployment
• Scale replicas if necessary

📊 Dashboard:
https://grafana.company.com

@backend-oncall
```

#### 🧠 High Memory Usage

```markdown
🧠 _HIGH MEMORY USAGE_

🟠 Severity: Warning

📦 Service: inventory-service
🌍 Environment: Production
🖥️ Host: node-02

Memory Usage
Current: 91%
Threshold: 90%

CPU
Current: 42%

Heap
Used: 3.8 GB
Max: 4 GB

Possible Causes
• Memory leak
• Cache growth
• Large batch processing

Recommended Actions
• Review heap metrics
• Check GC logs
• Restart only if necessary

📊 Dashboard:
https://grafana.company.com

@backend-oncall
```

### Configuring Alerts in Grafana

1. Navigate to the **Alerting** tab in Grafana.
2. Alert rules (`rules.yml`), notification templates (`templates.yml`), and contact points (`contact_points.yml`) are automatically provisioned from `docker/grafana/provisioning/alerting/`.
3. Configure **Contact Points** (like Slack, Telegram, Webhook, or Email) to route these standardized notifications to the `@backend-oncall` team.

# FlowForge — Microservices-Based Workflow Automation Platform

FlowForge is a workflow automation platform built using Java Spring Boot microservices. It allows users to create, configure, manage, and execute workflows through a visual React-based editor.

The platform uses asynchronous task processing with Apache Kafka, transactional outbox publishing, retry handling, idempotency, service discovery, API gateway security, and distributed monitoring.

## Architecture

```mermaid
flowchart TD
    UI[React Frontend] --> GW[API Gateway]
    GW --> AUTH[Auth Service]
    GW --> WF[Workflow Service]
    GW --> EX[Execution Service]
    EX --> DB[(PostgreSQL)]
    EX --> OUT[Transactional Outbox]
    OUT --> K[Apache Kafka]
    K --> WORKER[Worker Service]
    WORKER --> DB
    WORKER --> K
    DISC[Eureka Discovery Server]
    GW --> DISC
    AUTH --> DISC
    WF --> DISC
    EX --> DISC
    WORKER --> DISC
    PROM[Prometheus] --> GW
    PROM --> AUTH
    PROM --> WF
    PROM --> EX
    PROM --> WORKER
    GRAF[Grafana] --> PROM
```

## Technology Stack

| Area | Technologies |
|---|---|
| Backend | Java 21, Spring Boot |
| Microservices | Spring Cloud, Eureka |
| API Gateway | Spring Cloud Gateway |
| Security | Spring Security, JWT |
| Messaging | Apache Kafka |
| Database | PostgreSQL |
| ORM and migrations | Spring Data JPA, Hibernate, Flyway |
| Resilience | Resilience4j |
| Monitoring | Spring Boot Actuator, Micrometer, Prometheus, Grafana |
| Frontend | React, TypeScript, Vite, Tailwind CSS |
| Workflow editor | React Flow |
| HTTP client | Axios |
| Infrastructure | Docker, Docker Compose |
| Build tool | Maven |

## Microservices

| Service | Port | Responsibility |
|---|---:|---|
| API Gateway | 8080 | Central entry point, routing, JWT verification |
| Auth Service | 8081 | User registration, login, JWT generation |
| Workflow Service | 8082 | Workflow CRUD, nodes, edges, lifecycle management |
| Execution Service | 8083 | Workflow execution coordination, task scheduling, retries, cancellation, outbox |
| Worker Service | 8084 | Asynchronous task consumption and execution |
| Eureka Server | 8761 | Service registration and discovery |

## Core Features

### Workflow Management
- Create, update, and delete workflows.
- Add and configure workflow nodes.
- Connect nodes using edges.
- Persist workflow graphs in PostgreSQL.
- Save and reload workflow configurations.
- Manage workflow lifecycle: DRAFT, ACTIVE, INACTIVE, and ARCHIVED.
- Prevent editing active and archived workflows.

### Workflow Execution
- Execute workflows through the backend.
- Process tasks sequentially according to workflow connections.
- Track execution and individual task status.
- View execution history, task outputs, and errors.
- Cancel running executions.
- Recover eligible executions after service restart.

### Asynchronous Processing
- Kafka-based task command and result messaging.
- Transactional outbox pattern for reliable event publishing.
- Retry handling with a maximum of three attempts.
- Dead Letter Topic (DLT) handling.
- Manual Kafka message acknowledgment.
- Idempotent task processing using database uniqueness constraints.
- Lease tokens and fencing to protect task ownership.

### Reliability and Resilience
- Resilience4j Circuit Breaker for Workflow Service communication.
- Circuit breaker states: CLOSED, OPEN, and HALF_OPEN.
- Retry and failure propagation.
- Execution isolation.
- Recovery of stale outbox publishing records.

### Monitoring
- Spring Boot Actuator endpoints.
- Prometheus metrics through Micrometer.
- Prometheus service scraping.
- Grafana monitoring dashboard support.

## Supported Workflow Nodes

| Node | Purpose |
|---|---|
| START | Workflow entry point |
| HTTP | Execute HTTP requests |
| DELAY | Pause execution for a configured duration |
| EMAIL | Email task handler |

## Project Structure

```text
flowforge/
├── frontend/
│   └── flowforge-ui/
├── services/
│   ├── api-gateway/
│   ├── auth-service/
│   ├── workflow-service/
│   ├── execution-service/
│   └── worker-service/
├── infrastructure/
│   ├── docker/
│   └── monitoring/
└── README.md
```

## Running the Project Locally

### Prerequisites

- Java 21
- Maven
- Node.js and npm
- Docker Desktop
- PostgreSQL and Apache Kafka (or use the provided Docker Compose setup)

### 1. Start Infrastructure

```powershell
cd C:\flowforge\infrastructure\docker
docker compose up -d
```

This starts the configured infrastructure containers, including PostgreSQL, Kafka, Worker Service, Prometheus, and Grafana.

### 2. Start Eureka Server

Start the Eureka discovery server from your IDE or its Maven project.

Eureka dashboard:

`http://localhost:8761`

### 3. Start Backend Services

Start the following services from your IDE or individual Maven projects:

1. Auth Service — 8081
2. Workflow Service — 8082
3. Execution Service — 8083
4. API Gateway — 8080

Worker Service runs through Docker Compose.

### 4. Start Frontend

```powershell
cd C:\flowforge\frontend\flowforge-ui
npm install
npm run dev
```

Frontend:

`http://localhost:5173`

### 5. Monitoring

- Prometheus: `http://localhost:9090`
- Grafana: `http://localhost:3000`

Configure Grafana with Prometheus as its data source using the Docker network address:

`http://prometheus:9090`

## Configuration

Configure environment-specific values using the appropriate application properties and Docker environment variables.

The Worker Service Docker configuration uses internal Docker network addresses:

- PostgreSQL: `postgres:5432`
- Kafka: `kafka:29092`
- Eureka running on the host: `host.docker.internal:8761`

Do not commit production credentials, JWT secrets, SMTP passwords, or other sensitive configuration values.

## Testing and Verification

The following scenarios have been manually verified during development:

- User registration and login through API Gateway.
- JWT-protected API access and unauthorized request rejection.
- Workflow creation, editing, saving, and reloading.
- Workflow activation and read-only behavior.
- Workflow deactivation and subsequent editing.
- Successful multi-node workflow execution.
- Task history and execution status tracking.
- HTTP task failure and retry behavior.
- Failure propagation preventing subsequent task execution.
- Execution isolation and preservation of previous execution history.
- Kafka consumer startup and message processing.
- Dead Letter Topic handling.
- Transactional outbox publishing and recovery.
- Idempotent task processing.
- Circuit breaker opening and recovery.
- Docker Compose restart verification.
- Prometheus Worker Service metrics endpoint verification.

## Engineering Notes

- Kafka processing provides at-least-once delivery; idempotency controls duplicate task effects.
- The transactional outbox reduces the risk of losing events between database commits and message publishing.
- Circuit breakers help prevent cascading failures during downstream service outages.
- Workflow execution state and task history are persisted for tracking and recovery.
- Docker Compose provides a repeatable local infrastructure environment.

## Future Enhancements

- Additional workflow node types.
- Scheduled and event-triggered workflows.
- More advanced execution visualization.
- Expanded integration and automated end-to-end tests.
- Cloud deployment and CI/CD automation.
- AI-assisted workflow configuration.

## Author

**Abhishek Dwivedi**

Java | Spring Boot | Microservices | React | PostgreSQL | Kafka

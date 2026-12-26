# FlowForge — Microservices-Based Workflow Automation Platform

FlowForge is a microservices-based workflow automation platform built with Java Spring Boot and React. It allows users to create, configure, manage, and execute workflows through a visual workflow editor.

The platform uses asynchronous task processing with Apache Kafka, a transactional outbox pattern, retry handling, idempotent task processing, service discovery, API Gateway security, and distributed monitoring.

## Architecture

```mermaid
flowchart TD
    UI[React Frontend] -->|REST API| GW[API Gateway]

    GW -->|HTTP| AUTH[Auth Service]
    GW -->|HTTP| WF[Workflow Service]
    GW -->|HTTP| EX[Execution Service]

    AUTH --> AUTHDB[(Auth Database)]
    WF --> WFDB[(Workflow Database)]
    EX --> EXDB[(Execution Database)]

    EX --> OUT[Transactional Outbox]
    OUT -->|Publish task commands| K[Apache Kafka]

    K -->|Consume commands| WORKER[Worker Service]
    WORKER --> WORKERDB[(Worker Database)]
    WORKER -->|Publish task results| K
    K -->|Consume results| EX

    DISC[Eureka Discovery Server]
    GW -.-> DISC
    AUTH -.-> DISC
    WF -.-> DISC
    EX -.-> DISC
    WORKER -.-> DISC

    PROM[Prometheus]
    PROM -.-> GW
    PROM -.-> AUTH
    PROM -.-> WF
    PROM -.-> EX
    PROM -.-> WORKER

    GRAF[Grafana] --> PROM
```

**Communication overview**

- **Synchronous communication:** The React frontend communicates with backend services through the API Gateway using REST APIs.
- **Asynchronous communication:** The Execution Service publishes task commands to Kafka. The Worker Service consumes commands, processes tasks, and publishes results back to Kafka.
- **Service discovery:** Eureka provides service registration and discovery.
- **Monitoring:** Prometheus collects application metrics, which are visualized through Grafana.

PostgreSQL runs in a shared container with separate logical databases for Auth, Workflow, Execution, and Worker services.

## Key Highlights

## Screenshots

### Dashboard
![FlowForge Dashboard](screenshots/dashboard.png)

### Visual Workflow Editor
![Workflow Editor](screenshots/workflow-editor.png)

### Execution Monitoring
![Execution Monitor](screenshots/execution-monitor.png)

### Failure and Retry Handling
![Failure and Retry](screenshots/failure-retry.png)

### Application Monitoring
![Grafana Monitoring](screenshots/grafana-monitoring.png)

- Microservices architecture using Java Spring Boot.
- JWT-based authentication and protected API Gateway routes.
- Visual workflow creation and graph management.
- Asynchronous task execution using Apache Kafka.
- Transactional Outbox pattern for reliable event publishing.
- Idempotent task processing with database-backed duplicate protection.
- Retry handling, failure propagation, and Dead Letter Topic support.
- Workflow execution cancellation and startup recovery.
- Circuit breaker implementation using Resilience4j.
- Service registration and discovery using Eureka.
- Application monitoring using Prometheus and Grafana.

## Technology Stack

| Category | Technologies |
|---|---|
| Backend | Java 21, Spring Boot |
| Frontend | React, TypeScript, Vite |
| API Communication | REST APIs, Spring Cloud Gateway |
| Authentication | Spring Security, JWT |
| Messaging | Apache Kafka |
| Database | PostgreSQL |
| Database Migration | Flyway |
| Service Discovery | Netflix Eureka |
| Resilience | Resilience4j |
| Monitoring | Spring Boot Actuator, Micrometer, Prometheus, Grafana |
| Frontend Workflow Editor | React Flow (`@xyflow/react`) |
| Infrastructure | Docker, Docker Compose |
| Build Tools | Maven, npm |

## Microservices

| Service | Port | Responsibility |
|---|---:|---|
| API Gateway | 8080 | Central entry point, request routing, JWT verification |
| Auth Service | 8081 | User registration, login, and JWT generation |
| Workflow Service | 8082 | Workflow management, nodes, edges, and lifecycle |
| Execution Service | 8083 | Execution orchestration, task state, retries, and outbox publishing |
| Worker Service | 8084 | Asynchronous task consumption and processing |
| Eureka Server | 8761 | Service registration and discovery |

### 1. Auth Service

- User registration and login.
- Password-based authentication.
- JWT generation for authenticated users.
- Authentication support for protected API routes.

### 2. Workflow Service

- Create, retrieve, update, and delete workflows.
- Manage workflow nodes and connections.
- Maintain workflow versions.
- Validate workflow structure before activation.
- Support workflow lifecycle states:
  - `DRAFT`
  - `ACTIVE`
  - `INACTIVE`
  - `ARCHIVED`
- Prevent graph modifications when a workflow is active or archived.

### 3. Execution Service

- Initiate workflow executions.
- Maintain execution and task states.
- Process task results received through Kafka.
- Handle retries and failure propagation.
- Support execution cancellation.
- Recover eligible executions after service restarts.
- Publish task commands through a transactional outbox.

### 4. Worker Service

- Consume task commands from Kafka.
- Execute supported task handlers.
- Publish task results back to Kafka.
- Handle retry and failure scenarios.
- Use database-backed idempotency to prevent duplicate task processing.
- Use lease tokens to protect task ownership during processing.

### 5. API Gateway

- Route requests to the appropriate microservice.
- Verify JWTs for protected endpoints.
- Allow public authentication routes.
- Reject unauthorized requests.
- Provide a centralized API entry point.

### 6. Eureka Server

- Register backend service instances.
- Enable service discovery.
- Support service-to-service communication through registered services.

## Core Features

### Visual Workflow Editor

Users can create workflows through a visual editor with configurable nodes and connections.

Supported node types:

| Node | Description |
|---|---|
| START | Entry point of a workflow |
| HTTP | Executes an HTTP request |
| DELAY | Delays execution for a configured duration |
| EMAIL | Executes an email task handler |

The editor supports node configuration, connection management, workflow saving, and execution monitoring.

### Workflow Lifecycle Management

Workflows support four lifecycle states:

- **DRAFT:** Workflow can be edited and activated.
- **ACTIVE:** Workflow is available for execution and its graph is read-only.
- **INACTIVE:** Workflow is deactivated and can be edited or reactivated.
- **ARCHIVED:** Workflow is archived and cannot be edited or reactivated.

### Asynchronous Task Processing

The Execution Service publishes task commands to Kafka, and the Worker Service processes them asynchronously.

The result is sent back through Kafka and consumed by the Execution Service to update execution progress.

### Transactional Outbox

The transactional outbox pattern is used to coordinate database state changes and event publishing.

- Task commands are first stored in the outbox.
- A scheduled publisher publishes pending events to Kafka.
- Published events are marked accordingly.
- Stale publishing records can be recovered.

This helps reduce the risk of losing task commands when a service encounters a failure during publishing.

### Reliability and Fault Handling

- Configured retry handling for failed tasks.
- Dead Letter Topic support for messages that cannot be processed.
- Idempotent task processing using database constraints.
- Lease-token-based task ownership protection.
- Execution cancellation.
- Startup recovery for eligible executions.
- Circuit breaker protection for Execution Service calls to Workflow Service.

### Monitoring and Observability

- Spring Boot Actuator health and metrics endpoints.
- Prometheus metrics collection.
- Grafana dashboards for monitoring.
- Resilience4j circuit breaker metrics.

## Project Structure

```text
Flowforge/
│
├── frontend/
│   └── flowforge-ui/
│       ├── src/
│       │   ├── api/
│       │   ├── assets/
│       │   ├── components/
│       │   ├── hooks/
│       │   ├── layout/
│       │   ├── nodes/
│       │   ├── pages/
│       │   ├── store/
│       │   ├── types/
│       │   └── utils/
│       └── package.json
│
├── services/
│   ├── api-gateway/
│   ├── auth-service/
│   ├── workflow-service/
│   ├── execution-service/
│   └── worker-service/
│
├── infrastructure/
│   └── docker/
│       └── docker-compose.yml
│
├── README.md
└── .gitignore
```

## Local Setup

### Prerequisites

Install the following:

- Java 21
- Maven
- Node.js and npm
- Docker Desktop
- Git

### 1. Clone the repository

```powershell
git clone https://github.com/Abhishek-DVD/Flowforge.git
cd Flowforge
```

### 2. Configure environment variables

Review the `.env.example` files and configure the required local environment variables.

At minimum, configure:

- `DB_PASSWORD`
- `GRAFANA_ADMIN_PASSWORD`

Configure service-specific database and application settings where required.

Do not commit actual `.env` files or credentials.

### 3. Start infrastructure

```powershell
cd infrastructure/docker
docker compose up -d
```

This starts the containerized infrastructure, including PostgreSQL, Kafka, Worker Service, Prometheus, and Grafana.

### 4. Start backend services

Start the following Spring Boot services from their respective service directories:

1. Eureka Server
2. Auth Service
3. Workflow Service
4. Execution Service
5. API Gateway

Use Maven:

```powershell
mvn spring-boot:run
```

Ensure the required environment variables and database configurations are available to each service.

### 5. Start the frontend

```powershell
cd frontend/flowforge-ui
npm install
npm run dev
```

Open the frontend at:

```text
http://localhost:5173
```

## Application URLs

| Component | Local URL |
|---|---|
| Frontend | http://localhost:5173 |
| API Gateway | http://localhost:8080 |
| Auth Service | http://localhost:8081 |
| Workflow Service | http://localhost:8082 |
| Execution Service | http://localhost:8083 |
| Worker Service | http://localhost:8084 |
| Eureka Dashboard | http://localhost:8761 |
| Prometheus | http://localhost:9090 |
| Grafana | http://localhost:3000 |

## Kafka Topics

The application uses the following Kafka topics:

| Topic | Purpose |
|---|---|
| `workflow-task-commands` | Task commands published by the Execution Service |
| `workflow-task-commands.DLT` | Dead Letter Topic for unprocessable commands |
| `workflow-task-results` | Results published by the Worker Service |
| `workflow-notifications` | Workflow notification events |

## Database Design

PostgreSQL is used for persistent application data.

The services use separate logical databases:

| Database | Service |
|---|---|
| `flowforge_auth` | Auth Service |
| `flowforge_workflow` | Workflow Service |
| `flowforge_execution` | Execution Service |
| `flowforge_worker` | Worker Service |

Flyway manages database schema migrations.

## Testing and Verification

The following scenarios have been tested during development:

- User registration and login through the API Gateway.
- JWT-protected routes and unauthorized request rejection.
- Workflow creation, editing, saving, and retrieval.
- Workflow graph persistence after refresh.
- Workflow activation, deactivation, and read-only behavior.
- Successful execution of a multi-node workflow.
- Task history and execution status updates.
- HTTP task failure handling and configured retry attempts.
- Failure propagation preventing subsequent tasks from executing.
- Independent execution history across successful and failed runs.
- Kafka message processing and Dead Letter Topic behavior.
- Worker idempotency and duplicate task protection.
- Transactional outbox publishing and recovery.
- Resilience4j circuit breaker state transitions and recovery.
- Docker infrastructure restart and service registration.
- Prometheus metrics availability and Grafana connectivity.
- Frontend production build.

## Engineering Notes

- Kafka-based task processing provides asynchronous communication between execution orchestration and workers.
- Message delivery is designed around at-least-once processing; idempotency is used to protect against duplicate task execution.
- The transactional outbox improves reliability between database transactions and Kafka publishing.
- Retry handling and Dead Letter Topics help isolate processing failures.
- Separate logical databases provide service-level data separation within the shared PostgreSQL deployment.
- Docker Compose is used for local infrastructure orchestration.

## Future Enhancements

Potential improvements include:

- Conditional branching and parallel workflow execution.
- Additional workflow node types and integrations.
- Advanced execution scheduling.
- Enhanced authentication and authorization.
- Cloud deployment and CI/CD automation.
- AI-assisted workflow creation.

## Author

**Abhishek Dwivedi**

GitHub: [Abhishek-DVD](https://github.com/Abhishek-DVD)

Repository: [FlowForge](https://github.com/Abhishek-DVD/Flowforge)

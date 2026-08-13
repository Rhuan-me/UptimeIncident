# UptimeIncident: Automated Incident Remediation Orchestrator

[![Camunda 8](https://img.shields.io/badge/Orchestrator-Camunda%208%20Zeebe-orange?logo=camunda)](https://camunda.com/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.4-brightgreen?logo=springboot)](https://spring.io/projects/spring-boot)
[![Python](https://img.shields.io/badge/Python-3.11-blue?logo=python)](https://www.python.org/)
[![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker)](https://www.docker.com/)
[![CI/CD](https://img.shields.io/badge/CI%2FCD-GitHub%20Actions-2088FF?logo=githubactions)](https://github.com/)

A cloud-native, polyglot microservice platform designed for **automated incident triage and remediation**. The system choreographs service health metrics gathering, intelligent severity classification, and decision routing using **Camunda 8 (Zeebe)**, **Spring Boot 3 (Java 17)**, and **Python (Asyncio)**.

---

## Architecture Overview

The system follows an event-driven orchestration pattern powered by the Zeebe gRPC workflow engine:

```mermaid
graph TD
    Client[Monitoring / REST Client] -->|POST /api/v1/incidents/trigger| HC[ms-health-checker (Spring Boot)]
    HC -->|Deploy & Start Workflow| Zeebe[Zeebe Broker Engine]
    
    subgraph Incident Management Workflow (BPMN 2.0)
        Zeebe -->|Job: fetch-service-metrics| W1[MetricsWorker (Java)]
        W1 -->|Return CPU, Latency & Memory| Zeebe
        
        Zeebe -->|Job: analyze-incident-severity| W2[AnalyzerWorker (Python)]
        W2 -->|Return Severity & Action| Zeebe
        
        Zeebe --> Gateway{Exclusive Gateway\nseverity?}
        Gateway -->|= HIGH| EndHigh[End Event: Incident Escalated\nPagerDuty Alert]
        Gateway -->|= LOW| EndLow[End Event: Auto-Healing Executed\nService Restart]
    end

    Zeebe -->|Export Workflow State| ES[(Elasticsearch)]
    ES -->|Visualize Processes| Operate[Camunda Operate Dashboard]
```

### Microservices Responsibilities

1. **`ms-health-checker` (Java 17 / Spring Boot 3)**:
   - Exposes REST endpoint `/api/v1/incidents/trigger` to ingest incident events.
   - Deploys the BPMN workflow definition automatically on startup.
   - Implements `@JobWorker(type = "fetch-service-metrics")` to simulate telemetry metric extraction.
   - Awaits synchronous workflow execution results via Zeebe's `.withResult()` API.

2. **`ms-incident-analyzer` (Python 3.11 / `pyzeebe`)**:
   - Subscribes asynchronously to Zeebe job `analyze-incident-severity`.
   - Analyzes service health metrics:
     - `CPU > 85%` or `Response Time > 3000ms` $\rightarrow$ `severity = "HIGH"`, action = `PAGER_DUTY_ALERT`.
     - Otherwise $\rightarrow$ `severity = "LOW"`, action = `AUTO_RESTART_ATTEMPT`.

3. **Camunda 8 Infrastructure**:
   - **Zeebe**: Distributed, event-sourced workflow engine communicating over gRPC (port `26500`).
   - **Elasticsearch**: Persists process execution history, audit logs, and variables.
   - **Camunda Operate**: Real-time process visualizer and incident monitoring dashboard (port `8081`).

---

## Directory Structure

```text
UptimeIncident/
├── .github/
│   └── workflows/
│       └── ci-cd.yml                     # GitHub Actions CI/CD pipeline
├── bpmn/
│   └── incident-management.bpmn          # BPMN 2.0 executable workflow definition
├── ms-health-checker/                    # Spring Boot Microservice
│   ├── Dockerfile                        # Multi-stage container build (Maven + JRE 17)
│   ├── pom.xml                           # Dependencies (spring-zeebe-starter 8.5.0)
│   └── src/
│       └── main/
│           ├── java/com/example/uptime/
│           │   ├── UptimeApplication.java
│           │   ├── config/
│           │   │   └── ZeebeClientConfig.java
│           │   ├── controller/
│           │   │   └── IncidentController.java
│           │   └── worker/
│           │       └── MetricsWorker.java
│           └── resources/
│               ├── application.yml
│               └── bpmn/
│                   └── incident-management.bpmn
├── ms-incident-analyzer/                 # Python Microservice
│   ├── Dockerfile                        # Python 3.11-slim container build
│   ├── requirements.txt                  # pyzeebe==4.7.0
│   └── src/
│       └── main.py                       # Asynchronous Zeebe Python worker
├── docker-compose.yml                    # Multi-container orchestration stack
└── README.md
```

---

## Getting Started

### Prerequisites
- [Docker](https://docs.docker.com/get-docker/) and [Docker Compose](https://docs.docker.com/compose/) installed.
*(No local installation of Java, Maven, or Python is required; everything is compiled inside containers).*

### 1. Launch the Stack
Run the following command in the project root:

```bash
docker compose up -d --build
```

### 2. Verify Services Health
Ensure all containers are up and running:

```bash
docker compose ps
```

| Service | Container Name | Port | Description |
| :--- | :--- | :--- | :--- |
| `elasticsearch` | `elasticsearchhealthchecker` | `9200` | Process state storage |
| `zeebe` | `zeebe-brokerhealthchecker` | `26500` | Workflow orchestration engine |
| `operate` | `camunda-operatehealthchecker` | `8081` | Web dashboard UI |
| `ms-health-checker` | `ms-health-checker` | `8080` | Spring Boot REST API & Worker |
| `ms-incident-analyzer` | `ms-incident-analyzer` | - | Python Analytics Worker |

---

## API Reference & Testing

### Trigger Incident Workflow
`POST http://localhost:8080/api/v1/incidents/trigger`

#### Scenario 1: High Severity Incident (Escalation)
Trigger an incident with elevated resource usage:

```powershell
$body = '{"service_name": "payment-service", "cpu_usage": 95.0, "response_time": 4200}'
Invoke-RestMethod -Uri "http://localhost:8080/api/v1/incidents/trigger" -Method Post -ContentType "application/json" -Body $body
```

**Response (`200 OK`):**
```json
{
  "processInstanceKey": 2251799813685516,
  "bpmnProcessId": "incident-management-process",
  "version": 1,
  "status": "COMPLETED",
  "message": "Incident workflow completed successfully",
  "severity": "HIGH",
  "recommended_action": "PAGER_DUTY_ALERT",
  "evaluated_metrics": {
    "service_name": "payment-service",
    "cpu_usage": 95.0,
    "response_time": 4200,
    "memory_usage": 2048
  }
}
```

---

#### Scenario 2: Low Severity Incident (Auto-Healing)
Trigger an incident with normal/low telemetry values:

```powershell
$body = '{"service_name": "auth-service", "cpu_usage": 45.0, "response_time": 850}'
Invoke-RestMethod -Uri "http://localhost:8080/api/v1/incidents/trigger" -Method Post -ContentType "application/json" -Body $body
```

**Response (`200 OK`):**
```json
{
  "processInstanceKey": 2251799813685520,
  "bpmnProcessId": "incident-management-process",
  "version": 1,
  "status": "COMPLETED",
  "message": "Incident workflow completed successfully",
  "severity": "LOW",
  "recommended_action": "AUTO_RESTART_ATTEMPT",
  "evaluated_metrics": {
    "service_name": "auth-service",
    "cpu_usage": 45.0,
    "response_time": 850,
    "memory_usage": 2048
  }
}
```

---

## Monitoring via Camunda Operate

1. Open your browser and navigate to **[http://localhost:8081](http://localhost:8081)**.
2. Sign in with the default credentials:
   - **Username:** `demo`
   - **Password:** `demo`
3. Click on the **`incident-management-process`** to view real-time process execution paths, variable state, and audit trails.

---

## Continuous Integration (CI/CD)

Automated build and syntax validation are configured in [.github/workflows/ci-cd.yml](.github/workflows/ci-cd.yml) for every push and pull request to `main`:
- **Spring Boot Service**: Builds and packages JAR artifact with Java 17 Temurin and Maven.
- **Python Worker**: Resolves dependencies from `requirements.txt` and compiles AST bytecode via `py_compile`.

# FlashCampaign

<p align="center">
  <strong>Promotion campaigns. Controlled redemptions. One backend platform.</strong><br/>
  A Java 17 and Spring Boot microservices project for managing promotional campaigns, discount offers and the complete customer redemption lifecycle.
</p>

<p align="center">
  <img alt="Java 17" src="https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white"/>
  <img alt="Spring Boot 3.5.5" src="https://img.shields.io/badge/Spring%20Boot-3.5.5-6DB33F?logo=springboot&logoColor=white"/>
  <img alt="Spring Cloud 2025.0.3" src="https://img.shields.io/badge/Spring%20Cloud-2025.0.3-2E8B57?logo=spring&logoColor=white"/>
  <img alt="MySQL 8.4" src="https://img.shields.io/badge/MySQL-8.4-4479A1?logo=mysql&logoColor=white"/>
  <img alt="Docker Compose" src="https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white"/>
  <img alt="Project status" src="https://img.shields.io/badge/status-in%20active%20development-blue"/>
</p>

FlashCampaign is a standalone backend promotion platform that an e-commerce application can integrate with through REST APIs. It centralizes campaign and offer configuration, evaluates promotions during checkout, reserves redemption capacity, and records whether a redemption is confirmed, released or expired.

**It is not an online store, payment gateway or storefront.** Its job is to own promotion rules and redemption state so an e-commerce application does not have to implement that logic itself.

---

## Contents

- [Why FlashCampaign?](#why-flashcampaign)
- [How it works](#how-it-works)
- [Architecture](#architecture)
- [Services and modules](#services-and-modules)
- [Technology stack](#technology-stack)
- [Observability](#observability)
- [Run locally with Docker Compose](#run-locally-with-docker-compose)
- [Angular administration UI](#angular-administration-ui)
- [API access and Bruno collection](#api-access-and-bruno-collection)
- [Useful commands](#useful-commands)
- [Deployment direction](#deployment-direction)
- [Current scope and roadmap](#current-scope-and-roadmap)
- [Project documentation](#project-documentation)

## Why FlashCampaign?

Promotion logic often gets scattered across storefronts, checkout services and order-processing code. FlashCampaign provides a dedicated place to manage that logic.

The platform is designed around a few practical requirements:

- **Centralized promotion management:** create campaigns, configure offers and control their lifecycle.
- **Checkout-time evaluation:** retrieve promotion details and calculate the discount against a customer's cart.
- **Safe reservation:** reserve promotion capacity before an order is finalized.
- **Reliable completion:** confirm a reservation after a successful order, or release it when checkout fails or is cancelled.
- **Usage controls:** enforce campaign limits and per-customer redemption rules.
- **Retry safety:** use idempotency so a repeated checkout request does not create a second reservation for the same operation.

### Example business scenario

Imagine an online retailer launching a seasonal **20% off** promotion.

1. A campaign administrator creates a campaign and associates a discount offer with it.
2. The administrator activates the campaign and configures its redemption policy.
3. A customer enters the promotional code during checkout.
4. The e-commerce backend asks FlashCampaign to evaluate the promotion and reserve the eligible discount.
5. If the order succeeds, the e-commerce backend confirms the reservation.
6. If payment or checkout fails, the e-commerce backend releases the reservation. Reservations that are not completed are also eligible for expiry processing.

The e-commerce application remains responsible for its cart, order and payment workflows. FlashCampaign owns the promotion and redemption decisions.

## How it works

The main redemption lifecycle is:

~~~text
Checkout request
      |
      v
Validate promotion and customer eligibility
      |
      v
Calculate discount
      |
      v
Reserve redemption capacity
      |
      +-----------------------------+
      |                             |
      v                             v
Order succeeds                 Order fails / cancelled
      |                             |
      v                             v
Confirm reservation            Release reservation
      |                             |
      v                             v
Confirmed state                 Released state

Uncompleted reservations are handled by expiry processing.
~~~

Idempotency keys protect reservation operations against accidental duplicate submissions. Campaign-level and customer-level usage limits are checked as part of the redemption rules.

## Architecture

The repository is a Maven multi-module project with five Spring Boot applications. The two business services have separate responsibilities and separate MySQL databases. Eureka provides service discovery, and the API Gateway is the application entry point.

### Application architecture

~~~mermaid
flowchart TB
    Client["E-commerce application / API client"]
    Gateway["API Gateway<br/>Spring Cloud Gateway :8080"]
    Catalog["Promotion Catalog Service :8081<br/>Campaigns and Offers"]
    Redemption["Promotion Redemption Service :8082<br/>Policies and Redemption Lifecycle"]
    Eureka["Eureka Discovery Server :8761"]
    Admin["Spring Boot Admin :8085"]
    CatalogDB[("catalog_db")]
    RedemptionDB[("redemption_db")]

    Client --> Gateway
    Gateway --> Catalog
    Gateway --> Redemption
    Redemption -->|"OpenFeign + Eureka discovery"| Catalog
    Catalog --> CatalogDB
    Redemption --> RedemptionDB
    Catalog -. registers .-> Eureka
    Redemption -. registers .-> Eureka
    Gateway -. registers .-> Eureka
    Admin -. discovers and monitors .-> Eureka
~~~

### Observability architecture

~~~mermaid
flowchart LR
    Apps["FlashCampaign containers"]
    Prom["Prometheus"]
    Zipkin["Zipkin"]
    Alloy["Grafana Alloy"]
    Loki["Loki"]
    Grafana["Grafana"]

    Apps -->|"Actuator / Prometheus metrics"| Prom
    Apps -->|"Distributed traces"| Zipkin
    Apps -->|"Container stdout / stderr"| Alloy
    Alloy --> Loki
    Prom --> Grafana
    Zipkin --> Grafana
    Loki --> Grafana
~~~

Prometheus scrapes the application's Actuator metrics endpoint. The Gateway and business services are configured to export distributed traces to Zipkin. Grafana Alloy discovers Docker containers and forwards their logs to Loki. Grafana is provisioned with Prometheus, Loki and Zipkin data sources.

## Services and modules

| Module | Responsibility | Local port |
|---|---|---:|
| **api-gateway** | Routes incoming API requests to the appropriate service | 8080 |
| **promotion-catalog-service** | Owns campaign and offer configuration and lifecycle | 8081 |
| **promotion-redemption-service** | Owns redemption policies, discount evaluation, reservations, confirmation, release and expiry | 8082 |
| **discovery-server** | Eureka registry for service registration and discovery | 8761 |
| **admin-server** | Codecentric Spring Boot Admin console for application health and diagnostics | 8085 |

### Service boundaries

**Promotion Catalog Service**

Owns the campaign and offer side of the domain. It exposes APIs for administrators and consumers, persists catalog data in the catalog_db database, and publishes its service location through Eureka.

**Promotion Redemption Service**

Owns redemption policy and the reservation lifecycle. It persists redemption state and usage information in the redemption_db database. It calls the Catalog Service through an OpenFeign client resolved using Eureka and Spring Cloud LoadBalancer.

**API Gateway**

Provides one HTTP entry point for API consumers and routes catalog and redemption paths to their owning services. Internal service-to-service discovery remains separate from external API routing.

**Eureka and Spring Boot Admin**

Eureka tracks registered service instances. Spring Boot Admin discovers registered applications and provides a UI for operational diagnostics through Spring Boot Actuator.

## Technology stack

| Area | Technologies |
|---|---|
| Language and runtime | Java 17 |
| Application framework | Spring Boot 3.5.5 |
| Microservices | Spring Cloud 2025.0.3, Spring Cloud Gateway, Eureka, OpenFeign, LoadBalancer |
| Persistence | Spring Data JPA, Hibernate, MySQL 8.4 |
| Schema management | Flyway |
| API documentation | Springdoc OpenAPI / Swagger UI |
| Testing | JUnit 5, Mockito, Spring Boot Test, H2, Testcontainers dependencies |
| Metrics and diagnostics | Spring Boot Actuator, Micrometer, Prometheus |
| Distributed tracing | Micrometer Tracing, Brave, Zipkin |
| Logs and dashboards | Grafana Alloy, Loki, Grafana |
| Containers | Docker multi-stage builds, Docker Compose |
| Frontend | Angular 22, TypeScript, Bootstrap 5.3.9, Nginx |
| API workflow testing | Bruno |

## Observability

The local stack brings application metrics, traces and logs together:

| Signal | Collection path | Explore it in |
|---|---|---|
| Metrics | Actuator / Micrometer → Prometheus | Grafana / Prometheus |
| Traces | Micrometer Tracing → Zipkin | Zipkin / Grafana |
| Container logs | Docker Engine → Grafana Alloy → Loki | Grafana / Loki |

Grafana starts with Prometheus, Loki and Zipkin data sources provisioned from the repository. The current Alloy configuration reads Docker container logs through the Docker Engine socket, so keep the host and Alloy UI private.

## Run locally with Docker Compose

The repository includes Dockerfiles for all five Spring Boot applications and an optional Angular/Nginx frontend container. Compose starts the backend, MySQL and observability stack; the frontend is opt-in through the `frontend` profile.

### Prerequisites

- Git
- Docker Desktop (Windows/macOS) or Docker Engine (Linux)
- Docker Compose v2
- Enough memory for five Java services, MySQL and observability containers

### 1. Get the source code

~~~bash
git clone https://github.com/akshay-knows/flashcampaign.git
cd flashcampaign
git checkout main
git pull origin main
~~~

### 2. Configure local secrets

PowerShell:

~~~powershell
Copy-Item .env.example .env
notepad .env
~~~

macOS / Linux:

~~~bash
cp .env.example .env
nano .env
~~~

Replace every example password in .env before starting. The real .env file is ignored by Git and Docker build contexts.

### 3. Validate the Compose configuration

~~~bash
docker compose config
~~~

This checks and renders the Compose configuration. It does not build images or prove that the applications can start.

### 4. Build and start the platform

~~~bash
docker compose up --build -d
docker compose ps
~~~

The first startup builds the five application images and downloads the supporting images. Spring Boot services wait for MySQL health where configured, then connect to MySQL and Eureka using Docker Compose service names.

### 5. Application URLs

| Component | URL |
|---|---|
| Angular administration UI (optional profile) | [http://localhost:4200](http://localhost:4200) |
| API Gateway | [http://localhost:8080](http://localhost:8080) |
| Promotion Catalog API | [http://localhost:8081](http://localhost:8081) |
| Promotion Redemption API | [http://localhost:8082](http://localhost:8082) |
| Eureka Dashboard | [http://localhost:8761](http://localhost:8761) |
| Spring Boot Admin | [http://localhost:8085](http://localhost:8085) |

### 6. Observability URLs

| Tool | Purpose | URL |
|---|---|---|
| Grafana | Explore metrics, logs and traces | [http://localhost:3000](http://localhost:3000) |
| Prometheus | Inspect metrics and scrape targets | [http://localhost:9090](http://localhost:9090) |
| Zipkin | Search and inspect distributed traces | [http://localhost:9411/zipkin](http://localhost:9411/zipkin) |
| Loki | Log query API | [http://localhost:3100](http://localhost:3100) |
| Grafana Alloy | Collector status and component graph | [http://localhost:12345/graph](http://localhost:12345/graph) |

Grafana credentials are controlled by GRAFANA_ADMIN_USER and GRAFANA_ADMIN_PASSWORD in .env. In the local Docker Compose profile, Spring Boot Admin is intentionally available without a login and is bound to 127.0.0.1:8085. Non-local deployments must explicitly activate the prod profile and provide ADMIN_PASSWORD through the deployment secret manager; authentication remains enabled there.

> **First startup:** allow the databases and Spring Boot applications to complete initialization. Check docker compose ps and the service logs if a UI or API is not ready immediately.

## Angular administration UI

The repository includes a separate Angular 22 + TypeScript administration console in `frontend/`. Bootstrap 5.3.9 is used for the responsive layout and form controls. The UI has standalone components and dedicated services for campaign management, offer management, redemption policies and reservation lookup/creation.

### Start with Docker Compose

```bash
docker compose --profile frontend up --build -d
```

Open [http://localhost:4200](http://localhost:4200). The frontend is an independent Nginx container on the existing Compose network. It forwards same-origin `/api/` requests to the API Gateway, so browser calls do not need a separate CORS policy. The service is behind the optional `frontend` profile; ordinary `docker compose up` continues to start the backend stack without the UI.

For local Angular development:

```powershell
cd frontend
npm install
npm start
```

Open [http://localhost:4200](http://localhost:4200). The development server proxies `/api/` requests to the API Gateway at `http://localhost:8080`.

**Security boundary:** the current backend does not yet enforce user authentication for admin APIs, and the analytics API Gateway uses `AWS_IAM`. Keep the admin UI private/loopback-only. Do not add AWS access keys to Angular. Browser access to analytics requires Cognito-issued temporary credentials or a server-side signing proxy; the Analytics page documents this dependency. Public deployment must wait until backend authentication and authorization are implemented and verified.

The frontend is a separate deployable container and is not packaged into any Spring Boot service JAR. See [frontend/README.md](frontend/README.md) for build and deployment details.

## API access and Bruno collection

The Bruno collection is maintained under **bruno/FlashCampaign**.

It contains grouped requests for catalog operations, redemption policies, successful checkout, failed checkout/cancellation and health/documentation endpoints.

The Bruno Local environment uses the local Catalog and Redemption service URLs. Those direct service ports remain published on loopback for local API testing. The API Gateway is also available on port 8080.

Springdoc Swagger UI is available on the business services:

- Catalog: [http://localhost:8081/swagger-ui/index.html](http://localhost:8081/swagger-ui/index.html)
- Redemption: [http://localhost:8082/swagger-ui/index.html](http://localhost:8082/swagger-ui/index.html)

See the [Bruno collection guide](bruno/FlashCampaign/README.md) for collection-specific usage.

## Useful commands

### Application logs

~~~bash
docker compose logs -f promotion-catalog-service
docker compose logs -f promotion-redemption-service
docker compose logs -f api-gateway
~~~

### Observability logs

~~~bash
docker compose logs -f alloy loki prometheus grafana zipkin
~~~

### Restart a service

~~~bash
docker compose restart promotion-redemption-service
~~~

### Stop the containers

~~~bash
docker compose down
~~~

This stops and removes the containers and network but keeps the named data volumes.

### Reset local data

~~~bash
docker compose down -v
~~~

> **Warning:** docker compose down -v permanently deletes the named volumes, including both MySQL databases, Prometheus data, Loki data and Grafana state.

## Deployment direction

The Compose environment is intended for local development and a single-EC2 demonstration. It is not an ECS task-definition deployment.

The planned AWS direction is to run the application containers on **Amazon ECS with the EC2 launch type**, use ECR for images, RDS for managed MySQL, and an Application Load Balancer in front of the API Gateway. The exact AWS networking, IAM, task definitions, CI/CD and production monitoring configuration will be documented as those deployment steps are implemented and validated.

### Single EC2 Docker Compose demonstration

A single EC2 host can run this Compose setup when Docker Engine and Compose v2 are installed.

- Keep MySQL, internal application ports and observability UIs bound to loopback.
- Use SSH port forwarding for Grafana, Prometheus, Zipkin, Eureka and Spring Boot Admin.
- When placing an ALB in front of the Gateway, set APP_BIND_ADDRESS=0.0.0.0 and allow inbound port 8080 only from the ALB security group.
- Do not expose the Docker socket, Loki, Prometheus, Grafana, Alloy, Zipkin, Eureka or Admin Server directly to the public internet.

## Current scope and roadmap

### Implemented in the application

- Campaign and offer management.
- Campaign and offer lifecycle operations.
- Redemption policy configuration.
- Discount evaluation and reservation workflow.
- Confirmation, release and reservation expiry.
- Idempotency handling and redemption usage limits.
- Separate Catalog and Redemption persistence.
- Eureka discovery, API Gateway routing and Spring Boot Admin integration.
- Bruno API collection and automated tests in the service modules.

### Container and operations work

- Multi-stage Dockerfiles for all five application modules.
- Docker Compose definition for the five apps, MySQL and observability services.
- Prometheus, Zipkin, Loki, Grafana Alloy and Grafana configuration.
- Environment-variable template and local run guide.

**Validation status:** the repository contains the Docker and Compose configuration, but a successful full image build and end-to-end Compose startup should be confirmed on the target Docker host before treating the containerized deployment as validated.

### Planned next

- Build and run the full Compose stack locally; fix any image, configuration or startup issues found.
- Verify end-to-end API flows through the API Gateway while checking metrics, traces and logs.
- Prepare the AWS ECS EC2 infrastructure and deployment configuration.
- Implement the CI/CD workflow and deployment validation.
- Revisit authentication and authorization as a separate application capability.

## Project documentation

- [Commit message guidelines](COMMIT_GUIDELINES.md) — simple commit types, examples and commands.

- [Changelog](CHANGELOG.md) — notable project changes by date.
- [Bruno collection guide](bruno/FlashCampaign/README.md) — API request collection and environment usage.
- [Repository](https://github.com/akshay-knows/flashcampaign) — source code and ongoing project work.

## Contributing and feedback

This is an actively developed portfolio project. Issues, bug reports, implementation suggestions and constructive feedback are welcome through the repository's GitHub Issues.

---

<p align="center">
  <strong>FlashCampaign</strong><br/>
  Built to explore practical backend engineering: domain boundaries, REST APIs, service discovery, reliable redemption workflows, testing, containers and observability.
</p>


## Campaign Performance Analytics (AWS extension)

The analytics extension adds an asynchronous campaign performance pipeline without moving transactional records out of the existing Redemption MySQL database.

### Event flow

```text
Redemption Service transaction
  ├── Update redemption state in MySQL
  └── Insert versioned event into redemption_analytics_outbox
             |
             v
Scheduled outbox relay → Amazon SQS → Java 17 Lambda
                                      |
                                      v
                         S3 event objects (UTC date partition)
                                      |
                                      v
                              Athena SQL reports
                              /              \
                 EventBridge schedule     API Gateway
                         |                    |
                    Report Lambda        API Lambda
                         |                    |
                       SNS email          JSON response
```

The `campaign-analytics-contract` module contains the shared event schema. The Redemption Service writes RESERVED, CONFIRMED, RELEASED and EXPIRED events in the same MySQL transaction as their corresponding state transition. A scheduled relay publishes committed outbox rows to SQS with leases and exponential retry. Delivery is treated as at-least-once; the S3 writer uses eventId as a deterministic object key.

The `campaign-analytics-lambda` module builds one shaded JAR containing three handlers:

| Handler | Trigger | Responsibility |
|---|---|---|
| `RedemptionEventS3Handler` | SQS | Writes event JSON to S3 and returns partial batch failures |
| `DailyCampaignReportHandler` | EventBridge Scheduler | Runs Athena SQL for the previous UTC day and publishes a plain-text SNS email |
| `CampaignAnalyticsApiHandler` | API Gateway REST API | Returns campaign summary or daily breakdown JSON |

Athena DDL and a sample report query are under `aws/analytics/athena/`. Manual resource creation, IAM templates, environment variables and smoke-test steps are in [aws/analytics/CONSOLE_SETUP.md](aws/analytics/CONSOLE_SETUP.md).

### Build and test

```powershell
mvn -pl promotion-redemption-service -am clean test
mvn -pl campaign-analytics-lambda -am clean package
```

The SQS publisher is disabled by default for local development. Enable it only after a queue URL and an AWS IAM task role with `sqs:SendMessage` permission have been configured.

**Deployment status:** source code, SQL, IAM templates and Console instructions are included in this branch. AWS resources have not yet been created or deployed. One-object-per-event S3 writes are appropriate for a portfolio-scale workload; compaction or Firehose can be considered if throughput grows.

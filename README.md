# FlashCampaign

FlashCampaign is a Spring Boot promotion platform for creating campaigns, configuring discount offers and managing customer redemptions.

## Services

| Service | Purpose | Port |
|---|---|---:|
| API Gateway | Main API entry point | 8080 |
| Promotion Catalog | Campaign and offer management | 8081 |
| Promotion Redemption | Quote, reserve, confirm, release and expiry workflows | 8082 |
| Eureka Discovery Server | Service registration and discovery | 8761 |
| Spring Boot Admin | Application health and diagnostics | 8085 |

The two business services use separate MySQL databases. Redemption calls Catalog through a Eureka-discovered Feign client. The Gateway routes public API paths to the appropriate service.

## Run locally

Requirements: Docker Engine or Docker Desktop with Docker Compose v2.

From the repository root, in PowerShell:

```powershell
Copy-Item .env.example .env
notepad .env
docker compose config
docker compose up --build -d
docker compose ps
```

Replace every example password in `.env` before starting. Compose builds all five application images, starts MySQL, and starts the observability tools.

### Application URLs

- API Gateway: http://localhost:8080
- Catalog Service: http://localhost:8081
- Redemption Service: http://localhost:8082
- Eureka Dashboard: http://localhost:8761
- Spring Boot Admin: http://localhost:8085

Bruno's current Local environment can continue to call Catalog and Redemption directly. The Gateway is also available on port 8080.

### Observability URLs

- Grafana: http://localhost:3000
- Prometheus: http://localhost:9090
- Zipkin: http://localhost:9411/zipkin
- Loki API: http://localhost:3100
- Grafana Alloy UI: http://localhost:12345/graph

Grafana is provisioned with Prometheus, Loki and Zipkin data sources. Prometheus scrapes each Spring Boot application's `/actuator/prometheus` endpoint. Gateway, Catalog and Redemption export distributed traces to Zipkin. Grafana Alloy discovers Docker containers and ships their stdout/stderr logs to Loki.

Grafana credentials come from `GRAFANA_ADMIN_USER` and `GRAFANA_ADMIN_PASSWORD` in `.env`. Spring Boot Admin credentials come from `ADMIN_USERNAME` and `ADMIN_PASSWORD`.

## Run on a single EC2 Docker host

This Compose setup can also run on one EC2 instance with Docker Engine and the Compose v2 plugin installed.

1. Clone the repository and check out `main`.
2. Create `.env` from `.env.example` and replace all example passwords.
3. Keep the default loopback bindings for MySQL, service ports and observability tools.
4. Run `docker compose up --build -d`.

For workstation access to Grafana, Prometheus, Zipkin, Eureka and Spring Boot Admin, use SSH port forwarding. Do not expose these management ports to the public internet.

When an Application Load Balancer is used in front of the Gateway, set `APP_BIND_ADDRESS=0.0.0.0` in `.env` and allow inbound TCP 8080 in the EC2 security group only from the ALB security group. Do not publish the internal service, database or observability ports publicly.

This is a single-host Docker Compose setup for local development and an EC2 demonstration. It is not an ECS task definition. The later ECS deployment should use ECS services/task definitions and CloudWatch for infrastructure and container operations.

## Useful commands

```bash
docker compose ps
docker compose logs -f promotion-catalog-service promotion-redemption-service
docker compose logs -f alloy loki
docker compose restart promotion-redemption-service
docker compose down
```

To remove the containers and **permanently delete the named volumes** (MySQL databases, Prometheus metrics, Loki logs and Grafana state):

```bash
docker compose down -v
```

## Operational notes

- Application containers use the `prod` Spring profile. This excludes local development seed migrations and the Admin Server's local fallback password.
- Keep the real `.env` file private; it is excluded by `.gitignore` and `.dockerignore`.
- Alloy mounts the Docker Engine socket to discover and read container logs. Docker socket access is highly privileged; keep Alloy private.
- The included Loki config is a single-node filesystem setup with authentication disabled. It is suitable for local/single-host evaluation, not hardened multi-node production.
- The Compose observability stack is for development/demo use. For a production ECS environment, use durable managed storage and private networking for any self-hosted observability components.

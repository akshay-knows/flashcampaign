# Changelog

Notable changes to FlashCampaign are recorded here in reverse chronological order.

This project is under active development. Entries describe functionality and repository changes that have been added; they do not imply a production deployment unless explicitly stated.

## [Unreleased] — 2026-12-22

### Added
- Angular 22 + TypeScript administration UI in `frontend/`, with Bootstrap 5.3.9, standalone page components, typed API services, request logging, and an Nginx container.
- Optional Docker Compose `frontend` profile that serves the UI on loopback and proxies API calls to the existing API Gateway without changing the Spring Boot modules.
- Shared versioned campaign analytics event contract and a Java 17 Lambda module with SQS-to-S3, Athena API and scheduled SNS report handlers.
- Transactional analytics outbox in the Redemption Service, including claim leases, retry/backoff state and optional SQS publishing (disabled by default locally).
- Campaign ID/name snapshots on redemption records and Catalog-to-Redemption internal response enrichment.
- Athena database/table DDL, S3 partition projection, sample analytics SQL, IAM templates and an AWS Console setup guide.
- Simple commit message guidelines in `COMMIT_GUIDELINES.md`, linked from the root README.
- Campaign and offer management in the Promotion Catalog Service.
- Promotion Redemption Service with redemption-policy configuration and the quote/reserve/confirm/release lifecycle.
- Reservation expiry processing, idempotency handling, campaign/customer usage controls and redemption counters.
- Separate MySQL persistence for the Catalog and Redemption services, with Flyway-managed schema migrations.
- Eureka Discovery Server, Spring Cloud API Gateway and Codecentric Spring Boot Admin modules.
- Bruno collection covering catalog operations, redemption policies, successful checkout, failed checkout/cancellation and health/documentation requests.
- Multi-stage Java 17 Dockerfiles for all five Spring Boot applications.
- Docker Compose environment for the five applications, MySQL and local observability services.
- Prometheus scrape configuration for Actuator metrics.
- Zipkin tracing configuration for the Gateway and business services.
- Grafana Alloy Docker log collection with Loki as the log store.
- Grafana datasource provisioning for Prometheus, Loki and Zipkin.
- .env.example, .dockerignore and a root-level project guide.

### Changed
- Docker images default to the prod Spring profile so local-only seed migrations and local fallback credentials are not selected by container defaults.
- Container configuration uses Compose service DNS names for MySQL and Eureka rather than assuming those dependencies run on localhost.
- The root Maven aggregator includes the five application modules.
- The root README documents the business purpose, service boundaries, architecture, local Compose environment, observability and deployment direction.

### Validation status
- The frontend source and Docker configuration have been committed for review; Angular production build, container build and browser/API integration checks remain pending on a Docker/Node host.
- Analytics source code, tests, SQL and IAM templates have been added; local Maven test/package execution and AWS deployment still need developer verification.
- AWS analytics resources have not been created or deployed; no runtime event processing or email delivery is claimed.
- Bruno end-to-end scenarios for successful checkout, failed checkout/release, idempotency conflicts, redemption limits and reservation expiry were exercised during application development.
- Dockerfiles, Compose definition and observability configuration have been committed, but a full Docker image build and complete Compose startup check remain to be run on a Docker host.
- AWS ECS deployment and CI/CD are planned work, not completed deployment capabilities.

---

## Changelog format

- **Added** — new features, modules, integrations, configuration or documentation.
- **Changed** — updates to existing behavior, architecture, configuration or developer workflows.
- **Fixed** — verified bug fixes.
- **Removed** — removed functionality or configuration.
- **Validation status** — significant test, build or deployment verification notes.

When a project milestone is completed, update this file and the root README in the same change so the documentation stays aligned with the implementation.

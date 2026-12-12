# Promotion Redemption Service

Standalone Spring Boot service for reserving, confirming, releasing and expiring promotional redemptions.

## Technology

- Java 17 / Spring Boot 3.5.5
- Spring Web (`RestClient` for synchronous Promotion Catalog calls)
- Spring Data JPA / Hibernate / MySQL
- Flyway
- Bean Validation
- Spring Security OAuth2 Resource Server and OAuth2 Client
- Actuator / Springdoc OpenAPI
- JUnit 5 / Mockito / H2 / Testcontainers / JaCoCo

## Port and database

- HTTP port: `8082` (Promotion Catalog Service uses `8081` in this project)
- Local database: `redemption_db`
- Migration location: `classpath:db/migration`

Activate profiles explicitly. For local development set `SPRING_PROFILES_ACTIVE=local`; for ECS set `SPRING_PROFILES_ACTIVE=prod` and provide `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` through environment variables / secrets.

## Package structure

- `common`: shared configuration, base entities and exception handling.
- `integration.catalog`: HTTP client and response DTOs for Promotion Catalog Service.
- `policy`: campaign-level redemption limits managed by this service.
- `usage`: per-customer usage counters for each campaign.
- `redemption`: reservation, confirmation, release and expiry use cases.
- `event`: redemption event contracts and publisher; SQS integration will be added with the event implementation.
- `scheduler`: reservation-expiry scheduling.

## Design boundaries

This service does not own products, carts, orders, payments, offers or campaigns. It calls Promotion Catalog Service to validate promotion details. The order/payment result is represented initially by internal confirm/release API calls from Postman. Inventory reservation remains the responsibility of the external order/inventory system.

No Kafka, Redis, Eureka or custom login service is included in the MVP. The Lambda analytics processor is a separate deployable component and will have its own dependencies.

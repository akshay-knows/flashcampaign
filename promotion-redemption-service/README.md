# Promotion Redemption Service

Standalone Spring Boot service for reserving, confirming, releasing and expiring promotional redemptions.

## Technology
- Java 17 / Spring Boot 3.5.5
- Spring Web / Spring Data JPA / Hibernate / MySQL
- Flyway database migrations
- Spring Cloud OpenFeign for synchronous Promotion Catalog Service calls
- Bean Validation / Actuator / Springdoc OpenAPI
- JUnit 5 / Mockito / H2 / Testcontainers / JaCoCo dependencies

## Service boundaries
Promotion Catalog Service owns offers, immutable offer versions and campaigns. Promotion Redemption Service owns redemption policies, per-customer usage counters, reservations and redemption lifecycle records. The services use separate MySQL databases; no cross-service foreign keys are created.

Order Management and Payment are external systems. During V1, Postman simulates their callbacks by calling the internal confirm and release endpoints. Inventory reservation remains the responsibility of the external order/inventory system.

## V1 security boundary
Custom authentication, JWT validation and OAuth2 are intentionally deferred to FlashCampaign V2. V1 accepts customerId in the reservation request for local development. Internal confirmation/release endpoints must be reachable only on a private network and must not be exposed publicly. Do not treat the V1 setup as production-secure until V2 security is implemented.

## Local configuration
- Promotion Catalog Service: port 8081 / database `catalog_db`
- Promotion Redemption Service: port 8082 / database `redemption_db`
- Flyway migration location: `classpath:db/migration`

Activate the local profile explicitly:

```powershell
$env:SPRING_PROFILES_ACTIVE="local"
$env:DB_PASSWORD="your-local-mysql-password"
$env:CATALOG_SERVICE_BASE_URL="http://localhost:8081"
```

For ECS, set `SPRING_PROFILES_ACTIVE=prod` and inject `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` and `CATALOG_SERVICE_BASE_URL` through task configuration / Secrets Manager.

## Policy APIs

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/v1/admin/campaigns/{campaignCode}/redemption-policy` | Create redemption limits |
| GET | `/api/v1/admin/campaigns/{campaignCode}/redemption-policy` | Retrieve policy and capacity |
| PATCH | `/api/v1/admin/campaigns/{campaignCode}/redemption-policy` | Update limits |
| PATCH | `/api/v1/admin/campaigns/{campaignCode}/redemption-policy/status` | Activate / deactivate |

Create-policy request:

```json
{
  "maxRedemptions": 1000,
  "maxPerCustomer": 2
}
```

## Redemption APIs

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/v1/redemptions/reservations` | Reserve a promotion; requires `Idempotency-Key` |
| GET | `/api/v1/redemptions/reservations/{reservationCode}?customerId=...` | Retrieve a customer's reservation |
| POST | `/api/v1/internal/redemptions/{reservationCode}/confirm` | Simulated order-success callback |
| POST | `/api/v1/internal/redemptions/{reservationCode}/release` | Simulated order-failure / cancellation callback |

Reservation request:

```http
POST /api/v1/redemptions/reservations
Idempotency-Key: checkout-attempt-1001
Content-Type: application/json
```

```json
{
  "customerId": "CUST-101",
  "promoCode": "SUMMER20",
  "cartReference": "CART-1001",
  "cartAmount": 2000.00,
  "currency": "INR"
}
```

For a 20% promotion on INR 2,000 with a maximum discount of INR 500, the calculated discount is INR 400 and the payable amount is INR 1,600.

Order-success callback body:

```json
{
  "orderReference": "ORD-10001"
}
```

Order-failure / cancellation callback body:

```json
{
  "reason": "ORDER_PAYMENT_FAILED"
}
```

## Core business rules
- Same customer + idempotency key + same request hash returns the original reservation.
- Reusing an idempotency key with a different request returns HTTP 409.
- Campaign policy counters track total reserved and confirmed redemptions.
- Customer usage counters track reserved and confirmed usage per customer and campaign.
- Counter-changing database operations lock in the order: campaign policy -> customer usage -> redemption.
- First-time customer usage rows are safely initialized while the campaign policy row is locked.
- Confirmation is idempotent for the same order reference.
- Release supports order failure before confirmation and cancellation after confirmation.
- Reservation expiry is processed by a scheduled batch job; it returns reserved capacity.
- An inactive policy blocks new reservations but does not prevent confirmation, release or expiry of existing reservations.
- The redemption stores a snapshot of the exact offer version and discount terms returned by Catalog Service.

## Deferred work
- Unit, repository, controller and integration tests: separate testing phase.
- Custom Authentication Service, JWT and OAuth2: FlashCampaign V2.
- SQS event publisher and the Java AWS Lambda analytics processor: separate AWS phase after testing. The Lambda processor is not part of this service implementation.

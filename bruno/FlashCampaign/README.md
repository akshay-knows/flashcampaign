# FlashCampaign APIs

Bruno collection for the FlashCampaign V1 services.

## Local infrastructure

| Component | URL | Purpose |
|---|---|---|
| API Gateway | `http://localhost:8080` | Single entry point for business APIs |
| Eureka Discovery Server | `http://localhost:8761` | Service registry and discovery dashboard |
| Codecentric Spring Boot Admin | `http://localhost:8085` | Application health and actuator monitoring |
| Promotion Catalog Service | `http://localhost:8081` | Direct diagnostics only |
| Promotion Redemption Service | `http://localhost:8082` | Direct diagnostics only |

All business API requests in this collection use `{{apiGatewayBaseUrl}}`. The direct service URLs are kept only for service-specific health, info, Swagger UI and OpenAPI requests.

The Admin Server local login defaults to username `admin` and password `flashcampaign-local-admin`. Override it with `ADMIN_USERNAME` and `ADMIN_PASSWORD`; never use the local default outside local development.

## Local startup order

1. Start Discovery Server.
2. Start Promotion Catalog Service.
3. Start Promotion Redemption Service.
4. Start API Gateway.
5. Start Admin Server.

The two business services and the gateway register with Eureka. The Admin Server discovers applications from Eureka, so a separate Spring Boot Admin Client dependency is not required in each business service.

## End-to-end order

1. Check gateway and service health and Swagger/OpenAPI endpoints.
2. Create and activate an Offer in the Catalog Service.
3. Create and activate a Campaign linked to the selected Offer version.
4. Create and activate the campaign's Redemption Policy.
5. Run either the successful checkout flow or the failed/cancelled checkout flow.
6. Optionally deactivate the policy, campaign and offer after testing.

The successful and failed checkout folders create separate reservations. Do not confirm and release the same reservation.

The Local environment captures generated offer, campaign, version and reservation identifiers. Use separate idempotency keys for successful and failed checkout. Change the relevant key before repeating the same reservation request.

V1 has no JWT authentication yet. Keep the gateway, Admin Server, Eureka registry and internal endpoints on a trusted local/private network.

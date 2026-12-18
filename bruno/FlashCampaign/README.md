# FlashCampaign APIs

Bruno collection for the FlashCampaign V1 services.

## Local services

- Promotion Catalog Service: `http://localhost:8081`
- Promotion Redemption Service: `http://localhost:8082`

## End-to-end order

1. Check service health and Swagger/OpenAPI endpoints.
2. Create and activate an Offer in the Catalog Service.
3. Create and activate a Campaign linked to the selected Offer version.
4. Create and activate the campaign's Redemption Policy.
5. Run either the successful checkout flow or the failed/cancelled checkout flow.
6. Optionally deactivate the policy, campaign and offer after testing.

The successful and failed checkout folders create separate reservations. Do not confirm and release the same reservation.

The Local environment captures generated offer, campaign, version and reservation identifiers. Use separate idempotency keys for successful and failed checkout. Change the relevant key before repeating the same reservation request.

V1 has no JWT authentication yet. Keep admin and internal endpoints on a trusted local/private network.

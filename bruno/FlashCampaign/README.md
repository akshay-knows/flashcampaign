# FlashCampaign Bruno Collection

Native Bruno collection for the FlashCampaign V1 APIs.

## Services

- Promotion Catalog Service: `http://localhost:8081`
- Promotion Redemption Service: `http://localhost:8082`

## Open in Bruno

1. Pull the latest repository changes.
2. In Bruno, choose **Open Collection**.
3. Select the `bruno/FlashCampaign` folder.
4. Select the **Local** environment.
5. Start both Spring Boot services and their databases.

## Recommended end-to-end order

1. **00 - Documentation & Health** — check health, Actuator and Swagger/OpenAPI endpoints.
2. **01 - Catalog - Offers** — create an offer, then activate it.
3. **02 - Catalog - Campaigns** — create a campaign linked to the offer version, then activate it.
4. **03 - Redemption - Policies** — create and activate the campaign redemption policy.
5. Run **either** the successful checkout folder **or** the failed/cancelled checkout folder.
6. **06 - Optional Deactivation** — only after checkout testing is complete.

The create requests capture generated IDs and versions into the selected Bruno environment. Checkout requests use separate successIdempotencyKey and failedIdempotencyKey values from the Local environment, and capture the returned reservation code. Change the relevant key before repeating a reservation request.

**Important:** The successful and failed checkout folders create separate reservations. Do not confirm and release the same reservation. V1 does not yet have JWT authentication; keep admin and internal endpoints on a trusted local/private network.

## Local environment defaults

- `catalogBaseUrl`: `http://localhost:8081`
- `redemptionBaseUrl`: `http://localhost:8082`

Edit `environments/Local.bru` for your local ports or test data.

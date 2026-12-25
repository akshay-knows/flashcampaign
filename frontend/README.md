# FlashCampaign Web

Angular 22 + TypeScript administration UI using Bootstrap 5.3.9.

## Local development

Requirements: Node.js 22.22.3+ (supported Angular 22 line), npm and the FlashCampaign backend.

```powershell
cd frontend
npm install
npm start
```

Open http://localhost:4200. The Angular development server forwards same-origin `/api/` calls to the API Gateway at http://localhost:8080.

## Docker

Build from the repository root:

```bash
docker build -t flashcampaign-frontend:local ./frontend
```

The root Compose file includes the UI behind the optional `frontend` profile:

```bash
docker compose --profile frontend up --build -d
```

Open http://localhost:4200. The frontend is a separate container; it is not copied into any Spring Boot JAR and does not modify backend build modules.

## API integration

- Catalog operations call the existing API Gateway routes under `/api/v1/admin`.
- Redemption operations call the existing reservation endpoints under `/api/v1/redemptions`.
- Angular calls a same-origin `/api/v1` base path. Nginx proxies `/api/` to the API Gateway inside the Compose network, avoiding browser CORS configuration.
- The AWS analytics API is protected with API Gateway `AWS_IAM`. A browser must not contain long-lived AWS credentials. The Analytics screen explains that Cognito temporary credentials or a server-side signing proxy are needed before browser access is enabled. Bruno can continue to use SigV4 for API testing.

## Security and deployment

The backend currently documents authentication and authorization as future work. This UI is intended for local development/private demonstrations only. Do not expose its admin operations publicly until backend authentication, authorization, and transport security are implemented and verified.

The container binds to loopback in Compose by default. For ECS, deploy it as a separate static-web container/service and configure `API_GATEWAY_URL` to the reachable private API Gateway service endpoint. Use a private network and an authenticated access layer before public exposure.

The frontend logs request method, URL, status and duration only; request bodies, credentials and customer identifiers are not written to the console.

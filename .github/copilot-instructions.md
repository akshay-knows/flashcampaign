# FlashCampaign — GitHub Copilot Instructions

## Project context
FlashCampaign is a portfolio-grade promotion and redemption platform. Keep implementation truthful to the existing codebase and architecture; do not invent services, endpoints, AWS resources, or completed integrations.

## Architecture and boundaries
- Inspect the repository structure and existing implementation before editing.
- Keep promotion catalog (Campaign and Offer) in the catalog service and redemption lifecycle/reservation/idempotency/quota logic in the redemption service unless the user explicitly approves an architecture change.
- Preserve service ownership, API contracts, database schema, and existing behavior.
- Do not add a service, Lambda, queue, cache, outbox, or AWS component merely to showcase technology. Explain the concrete requirement first.
- Do not make direct Lambda-to-OLTP-database access the default analytics design.

## Backend conventions
- Java 17, existing Spring Boot 3.5.x conventions, Maven, Spring MVC, Spring Data JPA, Hibernate, and MySQL.
- Follow established package structure, naming, constructor injection, DTO/entity separation, validation, transaction boundaries, and global exception-handling patterns.
- Keep controllers thin; business rules belong in services and persistence concerns in repositories.
- Use explicit, meaningful exceptions and consistent API error responses. Avoid swallowing exceptions or logging secrets/payloads containing sensitive data.
- Preserve idempotency and concurrency/quota guarantees in redemption flows.
- Add focused JUnit 5 and Mockito tests for behavior changed; include boundary and failure cases where relevant.

## Frontend conventions
- Angular 22, TypeScript strictness, Bootstrap, and the repository's existing Angular style.
- Use standalone components where the app already follows that pattern; separate components, typed models, and API services.
- Keep components focused; put HTTP/business interaction in services and use typed request/response models.
- Prefer Angular's built-in mechanisms and current project conventions; avoid unnecessary libraries or abstractions.
- Do not expose AWS credentials, signing secrets, or server-side tokens in browser code. Respect API Gateway IAM constraints and document secure browser authentication requirements.
- Keep frontend build/deploy independent from backend startup. Never silently change backend Docker/Compose behavior to accommodate frontend work.

## Quality and workflow
- Make the smallest complete change; don't reformat unrelated files.
- Add/update tests and docs when behavior or setup changes.
- Run relevant Maven tests, Angular tests/build, formatting/lint, and Docker config/build checks when available. Report commands and actual results; never claim checks passed if not run.
- Treat SonarCloud reliability/security/maintainability findings as actionable. Fix root causes; do not suppress rules, lower Quality Gates, or add broad exclusions just to pass.
- Never commit credentials, account identifiers, tokens, secrets, local environment files, or generated build artifacts.
- Before finishing, summarize changed files, compatibility risks, validation performed, and any remaining limitations.

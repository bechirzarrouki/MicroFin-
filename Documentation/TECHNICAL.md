# MicroFin+ technical document

## Purpose and scope

MicroFin+ is a local teaching implementation of a microcredit platform for small merchants. A merchant is verified, receives a wallet, records sales, gains an alternative score from transaction activity, and can receive a loan. A configurable share of each later sale repays the oldest active loan. Staff operate the Angular dashboard. The README is the quick start; this document records design choices, flows, data ownership, security, testing, and limits.

## Architecture

```mermaid
flowchart LR
  UI[Angular dashboard] --> KC[Keycloak]
  UI --> GW[Spring Cloud Gateway]
  GW --> EU[Eureka]
  GW --> KYC[KYC]
  GW --> WAL[Wallet]
  GW --> TX[Transaction]
  GW --> SCORE[Scoring]
  GW --> LOAN[Loan]
  GW --> FRAUD[Fraud]
  GW --> NOTICE[Notification]
  CFG[Config Server] --> EU
  CFG --> KYC & WAL & TX & SCORE & LOAN & FRAUD & NOTICE & GW
  KYC --> PG[(PostgreSQL)]
  WAL --> PG
  LOAN --> PG
  TX --> MY[(MySQL)]
  SCORE --> MO[(MongoDB)]
  FRAUD --> MO
  NOTICE --> MO
  TX --> K[(Kafka)]
  LOAN --> K
  K --> SCORE & LOAN & NOTICE
  NOTICE --> WS[STOMP WebSocket]
  WS --> UI
```

Each service owns its data and schema. KYC, Wallet, and Loan use separate PostgreSQL databases; Transaction uses MySQL; Scoring, Fraud, and Notification use separate MongoDB databases. Flyway migrations define SQL tables; JPA validates them on boot. Spring Cloud Config serves YAML from `Backend/config-repo`, and Eureka lets the Gateway and Feign clients resolve services. Compose starts dependencies in health order. Only the Gateway, dashboard, identity provider, Config Server, Eureka, and databases' developer ports bind to localhost. Business service HTTP ports stay on the Compose network.

## Business flows

1. Staff register a merchant, and staff or the linked merchant upload KYC evidence. Approval requires both national ID and trade register records. A reviewer approves or rejects the merchant. Only verified merchants can open a wallet. Uploads are stored in a persistent Docker volume with authenticated download routes; the earlier metadata API remains for test fixtures.
2. A payment has a unique reference, a merchant, an owned active wallet, amount, and channel. Transaction calls Fraud through Feign. Blacklist rules block a payment; unusual amount or velocity sends it to manual review. Allowed payments credit the wallet with an idempotency key and are stored in MySQL.
3. Transaction publishes `TransactionCompleted` and `TransactionRefunded` Kafka messages after database commit. Scoring consumes these events and recalculates net revenue, count, score, eligibility, and score history from Transaction's 30-day sales summary. Loan consumes completed sales; if a loan is active, it debits the wallet by the loan's configured repayment rate. Notification consumes domain events, persists a notification, and sends it to `/topic/notifications/{merchantId}` by STOMP.
4. A loan application references an active wallet owned by the merchant and an active product. Approval checks a complete score and eligible amount, then credits the wallet. An unavailable wallet leaves the loan approved for idempotent disbursement retry. Repayments have idempotency keys and financial history is retained.
5. A refund cannot exceed the original completed payment. It debits the wallet and records a refund; insufficient funds return 422.

Kafka events are JSON envelopes with `eventId`, `eventType`, `version`, `occurredAt`, `producer`, `aggregateId`, and `payload`. Transaction and Loan publish their business events; Scoring, Loan, and Notification consume them. Notification listens to reserved merchant, wallet, scoring, and fraud topics as well, but those producers are **not implemented yet**. Kafka is not an outbox: a crash or broker failure between a database write and event publishing can leave a missing event. This is the main remaining reliability gap for a production financial system.

## API and CRUD coverage

All paths below are prefixed `/api` and go through the Gateway. Full field and state constraints are in controller request records and the [loan API](LOAN_API.md).

| Domain | CRUD and workflow paths |
|---|---|
| KYC | `/merchants`, `/merchants/{id}`, `/{id}/documents`, `/{id}/reviews`, `/{id}/review`, `/{id}/status`, `/{id}/contact` |
| Wallet | `/wallets`, `/wallets/{id}`, `/wallets/merchant/{merchantId}`, `/{id}/status`, `/{id}/credit`, `/{id}/debit`, `/{id}/operations` |
| Payments | `/transactions`, `/transactions/{reference}`, `/{reference}/approve`, `/{reference}/retry`, `/{reference}/refunds` |
| Scoring | `/scores`, `/scores/{merchantId}`, `/{merchantId}/recompute`, `/{merchantId}/history` |
| Loans | `/loans/products`, `/loans/products/{id}`, `/loans`, `/loans/{id}`, `/{id}/decision`, `/{id}/auto-decision`, `/{id}/disburse`, `/{id}/repayments` |
| Fraud | `/fraud/check`, `/fraud/checks`, `/fraud/blacklist`, `/fraud/alerts`, `/fraud/profiles` |
| Notification | `/notifications`, `/notifications/{id}`, `/{id}/read`, `/notifications/preferences/{userId}` |

## Security

Keycloak realm `microfin` contains `ADMIN`, `ANALYST`, and `MERCHANT`. The Angular app uses the public `microfin-web` client with authorization code and PKCE. Gateway validates JWT signature and issuer, maps realm roles, and applies the [RBAC matrix](RBAC.md). Merchant `/api/me/**` calls derive ownership from the token subject and a unique KYC `keycloakUserId` link; callers cannot choose the merchant or wallet ID for payments and loan applications. WebSocket STOMP CONNECT and SUBSCRIBE require a valid role JWT, merchant subscriptions are limited to their own topic, and client SEND frames are blocked. Service-to-service calls currently rely on the private Compose network, not mutual TLS or service credentials. Demo users and passwords in the realm import must be replaced before any shared deployment.

## Validation

`tests/e2e_smoke.py` verifies authentication, uniqueness, KYC before wallet creation, wallet ownership, insufficient funds, payment idempotency, Kafka score creation, loan approval/disbursement, automatic repayment, refund balance, notification delivery, and blacklist blocking. `tests/websocket_smoke.mjs` checks an authenticated live STOMP notification. The tests create uniquely named demo records so they can be rerun. Angular compiles with `npm run build`; backend Docker images compile with Java 21 in their build stage. The stack is a local demo, not a production deployment.

## Current limits

- KYC files are stored in a local Docker volume; remote object storage, malware scanning and a production retention policy are absent.
- Email preference is stored, but there is no email sender. Live WebSocket and REST notification history work.
- There is no transactional outbox, dead-letter workflow, or financial reconciliation job. Cross-service wallet operations are idempotent, but a service crash can still need manual reconciliation.
- The scoring formula and fraud rules are illustrative. They are not trained or validated credit models.
- The Angular dashboard supports staff review and merchant self-service; several maintenance endpoints remain API-only.
- A signed-in MERCHANT can create a business profile in the portal. Keycloak identity creation and role assignment still require an administrator. Deployment configuration and production secret management are absent.

The architectural images in `Documentation/Diagrams` can be included in the report and presentation directly. PlantUML sources are optional for the current repository; the editable Mermaid diagram above documents the deployed architecture.

# MicroFin+ — microcredit for small merchants

University AWD project, ESPRIT 2026–2027, class 4DAS I4, Great Business Bureau (GBB). MicroFin+ verifies merchants, records sales in wallets, calculates an alternative credit score, grants microloans, and repays loans from a share of later sales.

![Architecture](Documentation/Diagrams/architecture.png)

## Run the local demo

Requirements: Docker Desktop with a working Linux engine and Docker Compose. The complete stack, including Angular, runs in Compose. From the repository root:

```powershell
cd Backend
Copy-Item .env.example .env
docker compose up --build -d
docker compose ps
```

On Linux/macOS, use `cp .env.example .env`. Change the example passwords before using a shared computer or network. To prepare the merchant demonstration, run `python tests/bootstrap_demo_merchant.py` from the repository root once Compose is healthy. Open [the dashboard](http://localhost:4200) and sign in with `demo-admin`, `demo-analyst`, or `demo-merchant`; each uses `Demo123!`. These accounts are **local demo credentials only**. Keycloak is at [localhost:8180](http://localhost:8180), the API Gateway at [localhost:8080](http://localhost:8080), Eureka at [localhost:8761](http://localhost:8761), and Config Server at [localhost:8888](http://localhost:8888).

The Gateway requires a Keycloak JWT for `/api/**` and enforces [ADMIN, ANALYST, and MERCHANT permissions](Documentation/RBAC.md). Staff see an operational work queue; merchants see their own next step, sales, credit, updates, and account. A new merchant with a Keycloak account can create their business profile and upload KYC evidence in the portal. The web app uses authorization code with PKCE. The `microfin-test` Keycloak client uses password grant solely for automated local tests. Ports are bound to localhost; business services are reachable only inside the Compose network.

## Services

| Service | Store | Main resources and actions |
|---|---|---|
| KYC | PostgreSQL + file volume | Merchant CRUD, KYC uploads/downloads, reviews, verification status |
| Wallet | PostgreSQL | Wallet CRUD, status, balance, credit/debit ledger |
| Transaction | MySQL | Payments, fraud checks, approval/retry, refunds |
| Scoring | MongoDB | Scores, features, history, recompute, transaction event consumer |
| Loan | PostgreSQL | Loan products, applications, decisions, disbursements, repayments |
| Fraud | MongoDB | Checks, blacklist, alerts, risk profiles |
| Notification | MongoDB | Notification history, preferences, read state, Kafka consumer, STOMP push |

Spring Boot 3.5 / Java 21, Spring Cloud Gateway, Eureka, Config Server, OpenFeign, Resilience4j, Kafka, Keycloak, PostgreSQL, MySQL, MongoDB, and Angular 20 make up the stack. Flyway manages SQL schemas. The [technical document](Documentation/TECHNICAL.md) explains architecture, data flow, security, API coverage, and known limits. The [loan API](Documentation/LOAN_API.md) has request examples. Existing images live in `Documentation/Diagrams`; the presentation is in `Documentation/Presentation`.

## Verify

With Compose healthy, run from the repository root:

```powershell
.tools/python/python.exe tests/e2e_smoke.py
.tools/python/python.exe tests/merchant_signup_smoke.py
.tools/python/python.exe tests/rbac_smoke.py
.tools/python/python.exe tests/upload_smoke.py
node tests/websocket_smoke.mjs
node tests/merchant_websocket_smoke.mjs
```

Use `python3` or `python` if the portable Python is unavailable. Run the merchant bootstrap script before role and upload tests. These tests create demo audit records and exercise authentication, ownership, merchant profile registration and correction, KYC files, wallets, payments, Kafka scoring, loans, refunds, fraud, notifications, and authenticated WebSocket delivery. The Angular build and component checks are `cd Frontend/microfin-front; npm ci; npm run build; npm test -- --watch=false --browsers=ChromeHeadless`. Each backend module builds with Maven (`mvn -f Backend/<service>/pom.xml test`).

## Team

| Member | Service |
|---|---|
| Med Dhia Eddine HOURI | KYC |
| Elyes MILADI | Wallet |
| Nermine MISSAOUI | Transaction |
| Mohamed Amine TRABELSI | Scoring |
| Bechir ZARROUKI | Loan |
| Ayoub ZID | Fraud |
| Whole team | Notification |

See [setup guide](Documentation/SETUP_GUIDE.md) for development workflow. No deployment or public access is configured; this is a local teaching demo.

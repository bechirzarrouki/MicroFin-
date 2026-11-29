# Local verification — 29 November 2026

The complete Compose stack was built and run on Docker Desktop with the Linux engine. All 16 containers reported healthy: three databases, Kafka, Keycloak, Config Server, Eureka, API Gateway, seven business services, and Angular/Nginx. The frontend was available at `http://localhost:4200`; its API and WebSocket proxy paths reached the appropriate services. Business services have no host-published HTTP ports.

## Commands and results

| Check | Result |
|---|---|
| `docker compose --env-file .env.example config --quiet` | Passed |
| Docker image builds for modified services and frontend | Passed; Java 21 build stages |
| `npm run build` | Passed |
| `npm test -- --watch=false --browsers=ChromeHeadless` | 4 dashboard and merchant portal component tests passed |
| `.tools/python/python.exe tests/e2e_smoke.py` | Passed, latest run: merchant 12, wallet 11, loan 7, two payments, 20.00 TND automatic repayment, six notifications |
| `.tools/python/python.exe tests/merchant_signup_smoke.py` | Passed: fresh Keycloak merchant registered own profile, rejection and correction returned it to pending verification |
| `.tools/python/python.exe tests/rbac_smoke.py` | Passed: admin/analyst boundaries, merchant ownership, and payment |
| `.tools/python/python.exe tests/upload_smoke.py` | Passed: real upload/download, staff access, cross-owner denial, and file validation |
| `node tests/websocket_smoke.mjs` | Authenticated notification delivered; anonymous STOMP rejected |
| `node tests/merchant_websocket_smoke.mjs` | Own topic delivered; foreign topic subscriptions and client SEND rejected |
| `git diff --check` | Passed |

The end-to-end test verifies unauthorized Gateway rejection (401), analyst blacklist rejection (403), duplicate merchant rejection, required KYC documents and retention after approval, wallet creation only after verification, cross-merchant wallet isolation, insufficient funds, fraud review/approval and blacklist blocking, payment idempotency, Kafka score updates, net scoring after refunds, credit eligibility, disbursement, automatic repayment, refund balance, and notification creation. It creates unique demo audit records on each run.

The browser dashboard was visually checked after login with `demo-admin`; merchant selection, wallet/payment/loan panels, notifications, and marking a notification read worked without console errors. The merchant portal home, sales and account views were also visually checked with `demo-merchant`; a real KYC file was uploaded and appeared with a Download action. Merchant account registration and rejected profile correction were exercised through the Gateway integration test and Angular component checks, without a final manual browser walkthrough.

The stack is suitable as a local teaching demo. Reliability and deployment limits are listed in [TECHNICAL.md](TECHNICAL.md).

# Local verification — 29 November 2026

The complete Compose stack was built and run on Docker Desktop with the Linux engine. All 16 containers reported healthy: three databases, Kafka, Keycloak, Config Server, Eureka, API Gateway, seven business services, and Angular/Nginx. The frontend was available at `http://localhost:4200`; its API and WebSocket proxy paths reached the appropriate services. Business services have no host-published HTTP ports.

## Commands and results

| Check | Result |
|---|---|
| `docker compose --env-file .env.example config --quiet` | Passed |
| Docker image builds for modified services and frontend | Passed; Java 21 build stages |
| `npm run build` | Passed |
| `npm test -- --watch=false --browsers=ChromeHeadless` | 2 dashboard component tests passed |
| `.tools/python/python.exe tests/e2e_smoke.py` | Passed, latest run: merchant 8, wallet 8, loan 6, two payments, 20.00 TND automatic repayment, six notifications |
| `node tests/websocket_smoke.mjs` | Authenticated notification delivered; anonymous STOMP rejected |
| `git diff --check` | Passed |

The end-to-end test verifies unauthorized Gateway rejection (401), analyst blacklist rejection (403), duplicate merchant rejection, required KYC documents and retention after approval, wallet creation only after verification, cross-merchant wallet isolation, insufficient funds, fraud review/approval and blacklist blocking, payment idempotency, Kafka score updates, net scoring after refunds, credit eligibility, disbursement, automatic repayment, refund balance, and notification creation. It creates unique demo audit records on each run.

The browser dashboard was visually checked after login with `demo-admin`; merchant selection, wallet/payment/loan panels, notifications, and marking a notification read worked without console errors. The subsequent document metadata and refund controls were checked by Angular compile and component tests, plus their API paths through the end-to-end test. Those two controls were not manually clicked in the browser after the final rebuild.

The stack is suitable as a local teaching demo. Reliability and deployment limits are listed in [TECHNICAL.md](TECHNICAL.md).

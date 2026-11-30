# MicroFin+ developer setup

## Start the stack

Docker Desktop's Linux engine and Compose are required. In `Backend`, copy `.env.example` to `.env`, change passwords for any shared environment, then run `docker compose up --build -d`. The frontend is served at `http://localhost:4200`; the Gateway is at `http://localhost:8080`. `docker compose ps` should show all 16 containers healthy. Do not use `docker compose down -v` unless you intend to erase demo data.

## Work on a service

Services use Maven, Java 21, Spring Boot 3.5.16, Spring Cloud 2025.0.3, and package prefix `tn.esprit.gbb`. Configuration is served from `Backend/config-repo`. Each business service has its own database. SQL services use Flyway migrations and `ddl-auto: validate`, so a schema change needs a new migration. Service discovery comes from Eureka; Feign clients use service names. Do not put passwords in tracked config files.

Build an individual service with `mvn -f Backend/<service>/pom.xml test` and rebuild its image from `Backend` with `docker compose build <service>`. Use `docker compose up -d --no-build <service>` to restart it. On this Windows workspace the portable Maven binary is at `.tools/maven/apache-maven-3.9.11/bin/mvn.cmd`; Docker builds use Java 21 regardless of the host JDK.

For frontend changes: `cd Frontend/microfin-front`, `npm ci`, `npm run build`, and `npm test -- --watch=false --browsers=ChromeHeadless`. `npm start` uses `proxy.conf.json` to reach the local Gateway and WebSocket service. The Compose frontend uses Nginx for those paths.

## Integration checks

From the repository root, run `.tools/python/python.exe tests/e2e_smoke.py` and `node tests/websocket_smoke.mjs` while Compose is healthy. The tests intentionally leave uniquely named audit records. See [verification](VERIFICATION.md) and [technical design](TECHNICAL.md) for coverage and limits.

## Collaboration

Keep service changes on a feature branch and review the diff with the service owner. This local branch has not been pushed as part of the current implementation. Individual commit attribution and any later GitHub PR workflow should follow the team's submission requirements.

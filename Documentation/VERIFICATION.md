# Milestone 1 verification — 9 November 2026

- `mvn -q package` passed for Config Server, Eureka Server, API Gateway, and all seven business service skeletons with a Java 21 compilation target. The local build host used JDK 25 because JDK 21 is not installed there; Docker images build and run with Java 21.
- `npm run build` passed for the generated Angular 20 frontend.
- `docker compose --env-file .env.example config --quiet` passed in WSL Ubuntu.
- `docker compose --env-file .env.example up --build -d` started all fifteen containers. Config Server, Eureka Server, Gateway, all seven business services, PostgreSQL, MySQL, MongoDB, Kafka, and Keycloak reported healthy.
- All ten Spring Actuator health endpoints on ports 8888, 8761, and 8080–8087 returned HTTP 200.
- Config Server served `loan-service.yml`; Eureka listed `API-GATEWAY` and all seven business services.
- PostgreSQL contains `kyc_db`, `wallet_db`, and `loan_db`. MongoDB contains `scoring_db`, `fraud_db`, and `notification_db`. MySQL contains `transaction_db`.

The presentation is in `Documentation/Presentation`. The technical document and PlantUML source files remain to be added. The six teammate-owned service skeletons were generated centrally; their owners still need to contribute their own meaningful commits before grading.

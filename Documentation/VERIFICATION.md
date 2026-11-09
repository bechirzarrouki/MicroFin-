# Milestone 1 verification — 9 November 2026

- `mvn -q package` passed for Config Server, Eureka Server, API Gateway, and Loan Service with a Java 21 compilation target. The local build host used JDK 25 because JDK 21 is not installed there; Docker images build and run with Java 21.
- `npm run build` passed for the generated Angular 20 frontend.
- `docker compose --env-file .env.example config --quiet` passed in WSL Ubuntu.
- `docker compose --env-file .env.example up --build -d` started all nine services. Config Server, Eureka Server, Gateway, Loan Service, PostgreSQL, MySQL, MongoDB, Kafka, and Keycloak reported healthy.
- The four Spring Actuator health endpoints on ports 8888, 8761, 8080, and 8085 returned HTTP 200.
- Config Server served `loan-service.yml`; Eureka listed `API-GATEWAY` and `LOAN-SERVICE`.
- PostgreSQL contains `kyc_db`, `wallet_db`, and `loan_db`. MongoDB contains `scoring_db`, `fraud_db`, and `notification_db`. MySQL contains `transaction_db`.

The attached technical document, presentation, and PlantUML source files were unavailable during setup. Their destinations are reserved in `Documentation/`; add the originals when supplied. The six teammate-owned service projects remain for their owners to create and commit.

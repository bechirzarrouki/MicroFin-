# MicroFin+ service setup guide

The six service skeletons have been generated centrally to make the Milestone 1 stack start. Each owner must still add their own meaningful commits from their GitHub account on `feature/<service>-<topic>` and open a reviewed pull request to `develop`. Do not change another owner's service without coordination.

## Spring Initializr settings

Use [start.spring.io](https://start.spring.io/) with **Maven**, **Java**, **Spring Boot 3.5.16**, **Java 21**, **Jar**, group `tn.esprit.gbb`, artifact and name equal to the service name, and package `tn.esprit.gbb.kyc`, `.wallet`, `.transaction`, `.scoring`, `.fraud`, or `.notification` as appropriate. Add the Spring Cloud BOM version **2025.0.3** if Initializr does not add it automatically. All services need Spring Web, Actuator, Validation, Eureka Discovery Client, Config Client, OpenFeign, Resilience4j Circuit Breaker, and Spring for Apache Kafka. Add the database starter and driver below.

| Service | Owner | Port | Database | Additional dependencies |
|---|---|---:|---|---|
| `kyc-service` | Med Dhia Eddine HOURI | 8081 | PostgreSQL `kyc_db` | Spring Data JPA, PostgreSQL Driver |
| `wallet-service` | Elyes MILADI | 8082 | PostgreSQL `wallet_db` | Spring Data JPA, PostgreSQL Driver |
| `transaction-service` | Nermine MISSAOUI | 8083 | MySQL `transaction_db` | Spring Data JPA, MySQL Driver |
| `scoring-service` | Mohamed Amine TRABELSI | 8084 | MongoDB `scoring_db` | Spring Data MongoDB |
| `fraud-service` | Ayoub ZID | 8086 | MongoDB `fraud_db` | Spring Data MongoDB |
| `notification-service` | Whole team | 8087 | MongoDB `notification_db` | Spring Data MongoDB, WebSocket |

Put this `application.yml` in `src/main/resources`, replacing the service name and port:

```yaml
spring:
  application:
    name: kyc-service
  config:
    import: "optional:configserver:${CONFIG_SERVER_URL:http://localhost:8888}"
server:
  port: 8081
```

The matching datasource, Kafka, Eureka, and port configuration is already in `Backend/config-repo/<service>.yml`. For local runs, set the relevant database password environment variable and start Config Server and Eureka first. Do not commit passwords. Keep Milestone 1 free of business logic.

## Git steps

```bash
git fetch origin
git switch develop
git pull --ff-only origin develop
git switch -c feature/kyc-model
# The baseline project already exists in Backend/kyc-service.
# Add your entity skeletons, configuration refinements, tests, or API contracts.
git add Backend/kyc-service
git commit -m "feat(kyc): add merchant model"
git push -u origin feature/kyc-model
gh pr create --base develop --fill
```

Replace `kyc-service` and `kyc` with your assigned service and commit scope. The notification service should have its own shared branch and reviewed commit.

## Docker integration

Dockerfiles and Compose entries are already present for every service. Keep database, Kafka, and Eureka addresses configurable through environment variables as you implement each service. Do not add business logic to the Milestone 1 bootstrap commit.

# MicroFin+ service setup guide

Each owner creates their own service on `feature/<service>-init` and opens a pull request to `develop`. Do not copy another member's commit or create their service from the infrastructure branch.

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
git switch -c feature/kyc-service-init
# Generate in Backend/kyc-service, then add only your own service files.
git add Backend/kyc-service
git commit -m "feat(kyc): initialize service"
git push -u origin feature/kyc-service-init
gh pr create --base develop --fill
```

Replace `kyc-service` and `kyc` with your assigned service and commit scope. The notification service should have its own shared branch and reviewed commit.

## Docker integration

Add a Dockerfile and a Compose service for your project after your branch is merged. Follow the existing `loan-service` pattern and depend on your database, Kafka, and healthy Eureka. Configure the container hostname and bootstrap addresses through environment variables.

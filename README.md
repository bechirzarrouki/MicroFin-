# MicroFin+ — Plateforme de microcrédit pour petits commerçants

Projet AWD, ESPRIT 2026–2027, classe 4DAS I4, équipe Great Business Bureau (GBB). Enseignant : M. Abdessalem GHODBANI.

## Sujet

MicroFin+ fournit aux petits commerçants un wallet et un système d’encaissement, établit un score de crédit alternatif à partir des ventes et prévoit des microcrédits remboursés par un pourcentage de chaque vente. Le socle Milestone 1 est en place ; le premier lot métier local ajoute le CRUD des produits de prêt et des demandes en attente.

## Équipe

| Membre | Service |
|---|---|
| Med Dhia Eddine HOURI | `kyc-service` |
| Elyes MILADI | `wallet-service` |
| Nermine MISSAOUI | `transaction-service` |
| Mohamed Amine TRABELSI | `scoring-service` |
| Bechir ZARROUKI | `loan-service` |
| Ayoub ZID | `fraud-service` |
| Toute l'équipe | `notification-service` |

## Architecture

![Architecture](Documentation/Diagrams/architecture.png)

- Frontend : Angular 20.
- API Gateway : port 8080.
- Eureka Server : port 8761.
- Spring Cloud Config Server : port 8888, configuration native dans `Backend/config-repo`.
- Keycloak : port 8180.
- Communication prévue : REST/OpenFeign, Resilience4j, Kafka, WebSocket.
- Bases séparées : PostgreSQL (`kyc_db`, `wallet_db`, `loan_db`), MySQL (`transaction_db`), MongoDB (`scoring_db`, `fraud_db`, `notification_db`).

| Service | Port | Statut dans ce dépôt |
|---|---:|---|
| `kyc-service` | 8081 | Squelette présent ; contributions du propriétaire attendues |
| `wallet-service` | 8082 | Squelette présent ; contributions du propriétaire attendues |
| `transaction-service` | 8083 | Squelette présent ; contributions du propriétaire attendues |
| `scoring-service` | 8084 | Squelette présent ; contributions du propriétaire attendues |
| `loan-service` | 8085 | CRUD des produits et demandes de prêt en attente |
| `fraud-service` | 8086 | Squelette présent ; contributions du propriétaire attendues |
| `notification-service` | 8087 | Squelette présent ; contributions de l'équipe attendues |

Le Gateway contient les routes `/api/merchants/**`, `/api/wallets/**`, `/api/transactions/**`, `/api/scores/**`, `/api/loans/**`, `/api/fraud/**` et `/api/notifications/**`. Le premier lot métier est disponible dans `loan-service` ; les autres endpoints métier restent à implémenter.

## API des prêts

Les endpoints des produits et demandes de prêt sont décrits dans [Loan Service API](Documentation/LOAN_API.md). Les opérations de décision, décaissement et remboursement viendront ensuite.

## Structure

```text
Backend/
  api-gateway/  eureka-server/  config-server/  config-repo/
  kyc-service/  wallet-service/  transaction-service/  scoring-service/
  loan-service/  fraud-service/  notification-service/  docker-compose.yml
Frontend/microfin-front/
Documentation/Diagrams/  Documentation/Presentation/
README.md  .gitignore
```

Les sept services ont un socle démarrable et `loan-service` contient le premier lot métier. Les propriétaires ajoutent leurs contributions selon [le guide de création](Documentation/SETUP_GUIDE.md). La [présentation](Documentation/Presentation/MicroFin+%20%E2%80%94%20Soutenance.pptx) est présente ; les sources PlantUML et le dossier technique restent à ajouter.

## Démarrage

Prérequis : Docker Desktop avec moteur Linux, Docker Compose, Java 21 et Maven pour les builds locaux, Node.js 20.19+ ou 22.12+ ou 24+ pour Angular. Les projets Maven ciblent Java 21 et utilisent Spring Boot 3.5.16 avec Spring Cloud 2025.0.3.

```bash
cd Backend
cp .env.example .env
# Modifier tous les mots de passe de .env
docker compose up --build -d
```

Compose démarre les bases, Kafka et Keycloak, puis Config Server, Eureka, les sept microservices et Gateway. Vérifier `http://localhost:8888/loan-service/default`, `http://localhost:8761` et `http://localhost:8080/actuator/health`. Les applications n'exposent pas encore de Swagger UI.

Pour le frontend :

```bash
cd Frontend/microfin-front
npm install
npm start
```

Ouvrir `http://localhost:4200`. Le frontend est encore le squelette Angular généré par CLI.

## Collaboration

Branches `main` (stable), `develop` (intégration) et `feature/<service>-<topic>`. Chaque propriétaire ajoute ses contributions depuis son compte GitHub et ouvre une pull request vers `develop`, relue par un autre membre. Voir [le guide](Documentation/SETUP_GUIDE.md) et [les tâches](Documentation/TASKS.md).

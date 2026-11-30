# MicroFin+ follow-up tasks

Core services, dashboard, Docker stack, and integration flow are implemented. The following work would be needed for a production deployment or a broader course demonstration:

| Priority | Task | Current state |
|---|---|---|
| High | Transactional outbox and reconciliation for wallet/payment/loan events | Kafka producers send after DB commit; no durable outbox |
| High | Replace demo secrets and restrict Keycloak test client | Local demo credentials are imported by default |
| Medium | Production KYC object storage, scanning and retention | Local persistent upload volume works |
| Medium | Keycloak account creation and role assignment in product UI | Local bootstrap script and merchant self-registration of business profiles work |
| Medium | Email sender, retry and dead-letter handling | Real-time and REST notifications work; email preference is stored only |
| Medium | Additional Kafka producers for KYC, Wallet, Scoring, Fraud | Transaction and Loan publish; reserved topics are consumed by Notification |
| Medium | Monitoring, backup, and deployment manifests | Local Compose stack only |
| Low | More dashboard maintenance screens | Core workflows are available; several CRUD endpoints are API-only |

For the university submission, each service owner should review their assigned code and contribute identifiable work from their own account if individual contribution evidence is required. The repository should be pushed only when the team explicitly decides to publish this local work.

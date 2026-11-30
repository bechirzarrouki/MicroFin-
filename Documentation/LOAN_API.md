# Loan Service API

Use these paths through the secured API Gateway at `http://localhost:8080` with a staff Keycloak bearer token. Loan data lives in `loan_db`; Flyway creates the schema. Application amounts must be within an active product's range and the wallet must be active and owned by the merchant.

| Resource | Method | Path | Behavior |
|---|---|---|---|
| Products | GET, POST | `/api/loans/products` | List or create products |
| Products | GET, PUT, DELETE | `/api/loans/products/{id}` | Read, revise, or delete an unused product |
| Applications | GET, POST | `/api/loans` | List (optional `merchantId`) or create pending application |
| Applications | GET, PUT, DELETE | `/api/loans/{id}` | Read, revise, or delete a pending application |
| Decisions | GET | `/api/loans/{id}/decision` | Read decision |
| Decisions | PATCH | `/api/loans/{id}/decision` | Analyst approval/rejection |
| Decisions | POST | `/api/loans/{id}/auto-decision` | Apply score threshold automatically |
| Disbursement | POST | `/api/loans/{id}/disburse` | Retry an approved disbursement |
| Repayments | GET, POST | `/api/loans/{id}/repayments` | List or record a repayment |

Create a product:

```json
{"code":"MICRO-30","name":"Micro loan","minAmount":100.00,"maxAmount":1000.00,"repaymentRate":0.1000,"active":true}
```

Apply using the returned product ID and an active merchant wallet:

```json
{"merchantId":1,"walletId":1,"productId":1,"requestedAmount":300.00,"dueDate":"2027-01-31"}
```

Approve a pending application with `PATCH /api/loans/1/decision`:

```json
{"decidedBy":"demo-analyst","decision":"MANUAL_APPROVED","comment":"Eligible"}
```

Approval requires a nonpartial score and sufficient `maxEligibleAmount`. A successful approval credits the wallet and moves the loan to `DISBURSED`. If the wallet is temporarily unavailable, the loan stays `APPROVED`; retry `/disburse`. `AUTO_APPROVED` requires a score of at least 600 as well. Each later completed sale triggers an automatic repayment using the product rate copied onto the loan when it was created. Manual repayment:

```json
{"amount":20.00,"idempotencyKey":"repayment-unique-001"}
```

Financial history is retained. Only pending applications can be edited or deleted. Product deletion is blocked while applications reference it. Invalid input returns 400, missing resources 404, state or uniqueness conflicts 409, and credit eligibility failures 422.

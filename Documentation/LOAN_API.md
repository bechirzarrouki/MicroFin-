# Loan Service API (local implementation)

The first business slice covers loan products and pending loan applications. The service runs on port 8085; the same paths are routed through the API Gateway on port 8080. Flyway creates the PostgreSQL tables in `loan_db`, and Hibernate validates the schema at startup.

| Resource | Method | Path | Behavior |
|---|---|---|---|
| Products | GET | `/api/loans/products` | List products |
| Products | GET | `/api/loans/products/{id}` | Get one product |
| Products | POST | `/api/loans/products` | Create a product |
| Products | PUT | `/api/loans/products/{id}` | Replace product details |
| Products | DELETE | `/api/loans/products/{id}` | Delete a product with no applications |
| Applications | GET | `/api/loans` | List applications; optional `merchantId` filter |
| Applications | GET | `/api/loans/{id}` | Get one application |
| Applications | POST | `/api/loans` | Create a pending application |
| Applications | PUT | `/api/loans/{id}` | Revise a pending application |
| Applications | DELETE | `/api/loans/{id}` | Delete a pending application |

Create a product:

```json
{"code":"MICRO-30","name":"Micro loan","minAmount":100.00,"maxAmount":1000.00,"repaymentRate":0.0800,"active":true}
```

Create an application using the returned product ID:

```json
{"merchantId":1,"walletId":1,"productId":1,"requestedAmount":300.00,"dueDate":"2027-01-31"}
```

The product code is normalized to uppercase and must be unique. Amounts must be within the active product's range. An application starts in `PENDING`; its repayment rate is copied from the product so later product edits do not change that application. A product with applications cannot be deleted. Only pending applications can be revised or deleted, and their merchant cannot be changed. Invalid input returns HTTP 400; missing records return 404; state or uniqueness conflicts return 409.

This slice does not yet verify merchant and wallet IDs with their owning services. Scoring, approval, disbursement, repayments, authorization, and frontend screens remain to be implemented. The schema includes the existing `Repayment` and `LoanDecision` model tables, but this slice exposes no mutation endpoints for them.

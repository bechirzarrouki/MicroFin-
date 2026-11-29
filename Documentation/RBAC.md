# Role-based access control

Keycloak issues signed JWTs with realm roles. The Gateway verifies issuer and signature, maps `realm_access.roles`, and enforces the API rules below. The Angular UI shows tasks for the signed-in role, but the Gateway is the authority: hidden buttons alone never grant or deny access.

| Capability | ADMIN | ANALYST | MERCHANT |
|---|:---:|:---:|:---:|
| View staff data across merchants | ✓ | ✓ | — |
| Register merchants | ✓ | — | Own profile |
| Add KYC evidence, approve KYC | ✓ | ✓ | Upload own evidence |
| Create wallets, payments and loan applications | ✓ | ✓ | Own via `/api/me` |
| Review payments, loans and fraud alerts | ✓ | ✓ | — |
| Configure loan products | ✓ | — | — |
| Freeze wallets or post manual wallet operations | ✓ | — | — |
| Issue refunds, edit blacklist, delete merchant/notification records | ✓ | — | — |
| View own wallet, sales, score, loans, KYC evidence and notifications | — | — | ✓ |
| Correct and resubmit own business profile before verification | — | — | ✓ |
| Upload own KYC evidence | — | — | ✓ |
| Subscribe to notification topics | All merchants | All merchants | Own merchant only |
| Publish STOMP messages | — | — | — |

Merchant API paths are `/api/me/profile` (GET, POST, PUT), `/api/me/documents`, `/api/me/documents/upload`, `/api/me/documents/{id}/download`, `/api/me/wallet`, `/api/me/wallet/operations`, `/api/me/payments`, `/api/me/score`, `/api/me/loans`, `/api/me/loan-products`, and `/api/me/notifications`. The Gateway looks up the merchant by the token's Keycloak subject and supplies the merchant and wallet IDs to backend calls. Request-supplied IDs cannot redirect a payment or reveal another merchant's records. Staff use the existing `/api/**` resource paths; merchant tokens receive 403 on those paths.

To prepare the local merchant demo after Compose starts, run `python tests/bootstrap_demo_merchant.py`. It creates or finds `demo-merchant` in Keycloak, assigns the MERCHANT role, links a verified merchant record, opens its wallet, and ensures there is a loan product. The script is idempotent. The local demo accounts use password `Demo123!`; see the README. A new account with the MERCHANT role can register its own business profile in the portal. Keycloak account creation and role assignment still require an administrator.

The KYC service stores uploaded PDF/PNG/JPEG files in the persistent `kyc_uploads` Docker volume. Download checks the document's merchant owner. STOMP CONNECT and SUBSCRIBE require a valid JWT; merchant subscriptions are checked against the linked KYC identity, and client SEND frames are rejected.

`tests/merchant_signup_smoke.py`, `tests/rbac_smoke.py`, `tests/upload_smoke.py`, and `tests/merchant_websocket_smoke.mjs` exercise business registration and resubmission, API role boundaries, owner scoping, file access, and real-time topic isolation.

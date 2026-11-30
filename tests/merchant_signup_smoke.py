"""Create a fresh local MERCHANT identity and register its business through /api/me."""
import os
from pathlib import Path
import sys
import uuid

sys.path.insert(0, str(Path(__file__).resolve().parent))
from bootstrap_demo_merchant import token, call, require, KEYCLOAK, API, DEMO_PASSWORD


def main():
    admin = token("master", "admin-cli", os.environ.get("KEYCLOAK_ADMIN", "admin"),
                  os.environ.get("KEYCLOAK_ADMIN_PASSWORD", "change-me-keycloak"))

    def admin_call(method, path, data=None):
        nonlocal admin
        status, payload = call(KEYCLOAK, method, path, admin, data)
        if status == 401:
            admin = token("master", "admin-cli", os.environ.get("KEYCLOAK_ADMIN", "admin"),
                          os.environ.get("KEYCLOAK_ADMIN_PASSWORD", "change-me-keycloak"))
            status, payload = call(KEYCLOAK, method, path, admin, data)
        return status, payload

    suffix = uuid.uuid4().hex[:10]
    username = "signup-" + suffix
    status, payload = admin_call("POST", "/admin/realms/microfin/users", {
        "username": username, "enabled": True, "emailVerified": True,
        "email": username + "@example.test", "firstName": "New", "lastName": "Merchant",
        "credentials": [{"type": "password", "value": DEMO_PASSWORD, "temporary": False}]})
    require(status, 201, payload)
    status, users = admin_call("GET", "/admin/realms/microfin/users?username=" + username + "&exact=true")
    require(status, 200, users)
    user_id = users[0]["id"]
    status, role = admin_call("GET", "/admin/realms/microfin/roles/MERCHANT")
    require(status, 200, role)
    status, payload = admin_call("POST", f"/admin/realms/microfin/users/{user_id}/role-mappings/realm", [role])
    require(status, 204, payload)

    merchant_token = token("microfin", "microfin-test", username, DEMO_PASSWORD)
    status, payload = call(API, "GET", "/api/me/profile", merchant_token)
    require(status, 404, payload)
    data = {"firstName": "New", "lastName": "Merchant", "nationalId": "N" + suffix.upper(),
            "email": username + "@example.test", "phone": "5550110",
            "businessName": "Signup Shop " + suffix, "sector": "RETAIL", "address": "Test Street",
            "keycloakUserId": "forged-identity"}
    status, profile = call(API, "POST", "/api/me/profile", merchant_token, data)
    require(status, 200, profile)
    assert profile["keycloakUserId"] == user_id
    assert profile["status"] == "PENDING_VERIFICATION"
    status, loaded = call(API, "GET", "/api/me/profile", merchant_token)
    require(status, 200, loaded)
    assert loaded["id"] == profile["id"]
    staff = token("microfin", "microfin-test", "demo-analyst", DEMO_PASSWORD)
    status, rejected = call(API, "PATCH", f"/api/merchants/{profile['id']}/review", staff,
        {"reviewerId": "demo-analyst", "decision": "REJECTED", "comment": "Correct the address"})
    require(status, 200, rejected)
    assert rejected["status"] == "REJECTED"
    data["address"] = "Corrected Test Street"
    status, resubmitted = call(API, "PUT", "/api/me/profile", merchant_token, data)
    require(status, 200, resubmitted)
    assert resubmitted["status"] == "PENDING_VERIFICATION"
    assert resubmitted["address"] == data["address"]
    assert resubmitted["keycloakUserId"] == user_id
    status, payload = call(API, "GET", "/api/merchants", merchant_token)
    require(status, 403, payload)
    print(f"PASS: new merchant {username} registered and resubmitted own business profile {profile['id']}")


if __name__ == "__main__":
    main()

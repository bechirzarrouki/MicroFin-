"""Idempotently provision a linked local demo merchant after Compose starts.

Run: python tests/bootstrap_demo_merchant.py
Uses the example local credentials unless overridden by environment variables.
"""
import json
import os
import urllib.error
import urllib.parse
import urllib.request

KEYCLOAK = os.environ.get("MICROFIN_KEYCLOAK", "http://127.0.0.1:8180")
API = os.environ.get("MICROFIN_API", "http://127.0.0.1:8080")
DEMO_PASSWORD = os.environ.get("MICROFIN_DEMO_PASSWORD", "Demo123!")
OPENER = urllib.request.build_opener(urllib.request.ProxyHandler({}))


def token(realm, client, username, password):
    body = urllib.parse.urlencode({"grant_type": "password", "client_id": client,
                                   "username": username, "password": password}).encode()
    with OPENER.open(urllib.request.Request(
            f"{KEYCLOAK}/realms/{realm}/protocol/openid-connect/token", body,
            headers={"Content-Type": "application/x-www-form-urlencoded",
                     "Host": "localhost:8180"}), timeout=20) as response:
        return json.load(response)["access_token"]


def call(base, method, path, bearer, data=None):
    body = None if data is None else json.dumps(data).encode()
    headers = {"Authorization": "Bearer " + bearer, "Content-Type": "application/json"}
    if base == KEYCLOAK: headers["Host"] = "localhost:8180"
    request = urllib.request.Request(base + path, body, method=method, headers=headers)
    try:
        with OPENER.open(request, timeout=20) as response:
            status, raw = response.status, response.read()
    except urllib.error.HTTPError as error:
        status, raw = error.code, error.read()
    return status, json.loads(raw) if raw else None


def require(status, expected, payload):
    if status != expected:
        raise RuntimeError(f"Expected HTTP {expected}, got {status}: {payload}")
    return payload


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
    path = "/admin/realms/microfin/users?username=demo-merchant&exact=true"
    status, users = admin_call("GET", path)
    require(status, 200, users)
    if not users:
        status, payload = admin_call("POST", "/admin/realms/microfin/users", {
            "username": "demo-merchant", "enabled": True, "emailVerified": True,
            "email": "demo-merchant@microfin.local", "firstName": "Demo", "lastName": "Merchant",
            "credentials": [{"type": "password", "value": DEMO_PASSWORD, "temporary": False}]})
        require(status, 201, payload)
        status, users = admin_call("GET", path)
        require(status, 200, users)
    user_id = users[0]["id"]
    status, role = admin_call("GET", "/admin/realms/microfin/roles/MERCHANT")
    require(status, 200, role)
    status, payload = admin_call("POST",
        f"/admin/realms/microfin/users/{user_id}/role-mappings/realm", [role])
    require(status, 204, payload)

    staff = token("microfin", "microfin-test", "demo-admin", DEMO_PASSWORD)
    status, merchant = call(API, "GET", f"/api/merchants/user/{user_id}", staff)
    if status == 404:
        status, merchant = call(API, "POST", "/api/merchants", staff, {
            "firstName": "Demo", "lastName": "Merchant", "nationalId": "DEMO-MERCHANT-001",
            "email": "demo-merchant@microfin.local", "phone": "5550200",
            "businessName": "Demo Merchant Shop", "sector": "RETAIL",
            "address": "Demo Street", "keycloakUserId": user_id})
        require(status, 201, merchant)
    else:
        require(status, 200, merchant)
    merchant_id = merchant["id"]
    if merchant["status"] == "PENDING_VERIFICATION":
        status, documents = call(API, "GET", f"/api/merchants/{merchant_id}/documents", staff)
        require(status, 200, documents)
        for kind in ("NATIONAL_ID", "TRADE_REGISTER"):
            if not any(item["type"] == kind for item in documents):
                status, payload = call(API, "POST", f"/api/merchants/{merchant_id}/documents", staff,
                    {"type": kind, "fileName": f"{kind.lower()}.pdf",
                     "storagePath": f"demo://{kind.lower()}.pdf"})
                require(status, 201, payload)
        status, merchant = call(API, "PATCH", f"/api/merchants/{merchant_id}/review", staff,
            {"reviewerId": "demo-admin", "decision": "APPROVED", "comment": "Local demo account"})
        require(status, 200, merchant)
    status, wallet = call(API, "GET", f"/api/wallets/merchant/{merchant_id}", staff)
    if status == 404:
        status, wallet = call(API, "POST", "/api/wallets", staff, {"merchantId": merchant_id})
        require(status, 201, wallet)
    else:
        require(status, 200, wallet)
    status, products = call(API, "GET", "/api/loans/products", staff)
    require(status, 200, products)
    if not products:
        status, payload = call(API, "POST", "/api/loans/products", staff, {
            "code": "DEMO-MICRO", "name": "Demo microloan", "minAmount": 100,
            "maxAmount": 5000, "repaymentRate": 0.1, "active": True})
        require(status, 201, payload)
    print(f"READY: demo-merchant linked to merchant {merchant_id}, wallet {wallet['id']}")


if __name__ == "__main__":
    main()

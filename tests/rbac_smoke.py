"""Exercise ADMIN, ANALYST, and MERCHANT policy through the local Gateway."""
import json
import os
import urllib.error
import urllib.parse
import urllib.request

API = os.environ.get("MICROFIN_API", "http://127.0.0.1:8080")
KEYCLOAK = os.environ.get("MICROFIN_KEYCLOAK", "http://127.0.0.1:8180")
PASSWORD = os.environ.get("MICROFIN_DEMO_PASSWORD", "Demo123!")
OPENER = urllib.request.build_opener(urllib.request.ProxyHandler({}))
TOKENS = {}


def token(username):
    form = urllib.parse.urlencode({"grant_type": "password", "client_id": "microfin-test",
                                   "username": username, "password": PASSWORD}).encode()
    request = urllib.request.Request(
        KEYCLOAK + "/realms/microfin/protocol/openid-connect/token", form,
        headers={"Content-Type": "application/x-www-form-urlencoded", "Host": "localhost:8180"})
    with OPENER.open(request, timeout=20) as response:
        TOKENS[username] = json.load(response)["access_token"]
    return username


def call(method, path, bearer=None, data=None, expected=200, retry=True):
    headers = {"Content-Type": "application/json"}
    if bearer: headers["Authorization"] = "Bearer " + TOKENS[bearer]
    request = urllib.request.Request(API + path,
        None if data is None else json.dumps(data).encode(), method=method, headers=headers)
    try:
        with OPENER.open(request, timeout=30) as response:
            status, raw = response.status, response.read()
    except urllib.error.HTTPError as error:
        status, raw = error.code, error.read()
    if status == 401 and bearer and retry:
        token(bearer)
        return call(method, path, bearer, data, expected, retry=False)
    payload = json.loads(raw) if raw else None
    assert status == expected, f"{method} {path}: expected {expected}, got {status}: {payload}"
    return payload


def main():
    admin, analyst, merchant = (token(name) for name in
                                ("demo-admin", "demo-analyst", "demo-merchant"))
    call("GET", "/api/me/profile", expected=401)
    call("GET", "/api/merchants", merchant, expected=403)
    call("GET", "/api/wallets", merchant, expected=403)
    call("POST", "/api/transactions", merchant, data={"merchantId": 999999}, expected=403)
    call("GET", "/api/loans/products", merchant, expected=403)
    call("GET", "/api/me/profile", analyst, expected=403)
    call("POST", "/api/merchants", analyst, data={"businessName": "Denied"}, expected=403)
    call("POST", "/api/loans/products", analyst, data={"code": "DENIED"}, expected=403)
    call("POST", "/api/fraud/blacklist", analyst, data={"nationalId": "DENIED"}, expected=403)
    call("PATCH", "/api/wallets/10/status", analyst, data={"status": "FROZEN"}, expected=403)
    call("POST", "/api/wallets/10/debit", analyst, data={"amount": 1}, expected=403)
    call("POST", "/api/transactions/denied/refunds", analyst, data={"amount": 1}, expected=403)
    call("DELETE", "/api/merchants/10", analyst, expected=403)
    call("GET", "/api/merchants", analyst)
    call("GET", "/api/merchants", admin)

    profile = call("GET", "/api/me/profile", merchant)
    call("POST", "/api/me/profile", merchant, data={
        "firstName": "Duplicate", "lastName": "Merchant", "nationalId": "DENIED-DUPLICATE",
        "email": "duplicate@example.test", "phone": "555", "businessName": "Duplicate",
        "sector": "RETAIL", "address": "Test"}, expected=409)
    merchant_id = profile["id"]
    assert profile["keycloakUserId"]
    wallet = call("GET", "/api/me/wallet", merchant)
    assert wallet["merchantId"] == merchant_id
    call("GET", "/api/me/documents", merchant)
    call("GET", "/api/me/wallet/operations", merchant)
    call("GET", "/api/me/loan-products", merchant)
    call("GET", "/api/me/loans", merchant)
    call("GET", "/api/me/notifications", merchant)

    payment = call("POST", "/api/me/payments", merchant, {
        "amount": 25, "channel": "MOBILE", "customerPhone": "5551234",
        "merchantId": 999999, "walletId": 999999})
    assert payment["merchantId"] == merchant_id
    assert payment["walletId"] == wallet["id"]
    own = call("GET", "/api/me/payments?merchantId=999999", merchant)
    assert own and all(item["merchantId"] == merchant_id for item in own)
    print(f"PASS: admin/analyst boundaries, merchant {merchant_id} ownership and payment")


if __name__ == "__main__":
    main()

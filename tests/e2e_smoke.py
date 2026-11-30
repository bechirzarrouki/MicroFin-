"""Run a local MicroFin+ business-flow check against the API Gateway.

Requires the Docker Compose stack. This creates unique audit records rather than
deleting financial history. Run: python tests/e2e_smoke.py
"""
import json
import os
import time
import urllib.error
import urllib.parse
import urllib.request
import uuid
from decimal import Decimal

BASE = os.environ.get("MICROFIN_API", "http://127.0.0.1:8080")
OPENER = urllib.request.build_opener(urllib.request.ProxyHandler({}))
TOKEN = ""


def login(username="demo-admin"):
    global TOKEN
    form = urllib.parse.urlencode({
        "grant_type": "password", "client_id": "microfin-test", "username": username,
        "password": os.environ.get("MICROFIN_DEMO_PASSWORD", "Demo123!")
    }).encode()
    url = os.environ.get("MICROFIN_KEYCLOAK", "http://127.0.0.1:8180")
    request = urllib.request.Request(url + "/realms/microfin/protocol/openid-connect/token",
                                     form, headers={"Content-Type": "application/x-www-form-urlencoded",
                                                    "Host": "localhost:8180"})
    with OPENER.open(request, timeout=20) as response:
        TOKEN = json.load(response)["access_token"]


def call(method, path, data=None, expected=200, authenticated=True, retry=True):
    body = None if data is None else json.dumps(data).encode("utf-8")
    headers = {"Content-Type": "application/json"}
    if authenticated: headers["Authorization"] = "Bearer " + TOKEN
    request = urllib.request.Request(BASE + path, body, method=method, headers=headers)
    try:
        with OPENER.open(request, timeout=20) as response:
            status, raw = response.status, response.read()
    except urllib.error.HTTPError as error:
        status, raw = error.code, error.read()
    if status == 401 and authenticated and retry and expected != 401:
        login()
        return call(method, path, data, expected, authenticated, retry=False)
    payload = json.loads(raw) if raw else None
    assert status == expected, f"{method} {path}: expected {expected}, got {status}: {payload}"
    return payload


def until(label, action, predicate, seconds=45):
    deadline = time.time() + seconds
    last = None
    while time.time() < deadline:
        try:
            last = action()
            if predicate(last):
                return last
        except (AssertionError, urllib.error.URLError):
            pass
        time.sleep(2)
    raise AssertionError(f"Timed out waiting for {label}: {last}")


def money(value):
    return Decimal(str(value)).quantize(Decimal("0.01"))


def main():
    login()
    call("GET", "/api/merchants", expected=401, authenticated=False)
    login("demo-analyst")
    call("POST", "/api/fraud/blacklist", {"nationalId": "NOPE", "reason": "Forbidden",
         "addedBy": "analyst"}, 403)
    login()
    run = uuid.uuid4().hex[:10].upper()
    merchant_data = dict(firstName="Test", lastName="Merchant", nationalId="T" + run,
                         email=f"test-{run.lower()}@example.test", phone="5550100",
                         businessName="E2E Shop " + run, sector="RETAIL", address="Test Street")
    merchant = call("POST", "/api/merchants", merchant_data, 201)
    merchant_id = merchant["id"]
    assert merchant["status"] == "PENDING_VERIFICATION"
    call("POST", "/api/merchants", merchant_data, 409)
    call("POST", "/api/wallets", {"merchantId": merchant_id}, 409)
    call("PATCH", f"/api/merchants/{merchant_id}/review",
         {"reviewerId": "e2e-test", "decision": "APPROVED"}, 422)
    document = call("POST", f"/api/merchants/{merchant_id}/documents",
                    {"type": "NATIONAL_ID", "fileName": "id.pdf", "storagePath": "demo://id.pdf"}, 201)
    call("POST", f"/api/merchants/{merchant_id}/documents",
         {"type": "TRADE_REGISTER", "fileName": "trade.pdf", "storagePath": "demo://trade.pdf"}, 201)
    assert any(item["id"] == document["id"] for item in call("GET", f"/api/merchants/{merchant_id}/documents"))
    merchant = call("PATCH", f"/api/merchants/{merchant_id}/review",
                    {"reviewerId": "e2e-test", "decision": "APPROVED", "comment": "Verified"})
    assert merchant["status"] == "VERIFIED"
    call("DELETE", f"/api/merchants/{merchant_id}/documents/{document['id']}", expected=409)
    wallet = call("POST", "/api/wallets", {"merchantId": merchant_id}, 201)
    wallet_id = wallet["id"]
    assert money(wallet["balance"]) == 0
    other_data = dict(merchant_data, nationalId="U" + run,
                      email=f"other-{run.lower()}@example.test", businessName="Other Shop " + run)
    other_id = call("POST", "/api/merchants", other_data, 201)["id"]
    for doc_type in ("NATIONAL_ID", "TRADE_REGISTER"):
        call("POST", f"/api/merchants/{other_id}/documents",
             {"type": doc_type, "fileName": f"{doc_type}.pdf", "storagePath": f"demo://{doc_type}.pdf"}, 201)
    call("PATCH", f"/api/merchants/{other_id}/review",
         {"reviewerId": "e2e-test", "decision": "APPROVED"})
    other_wallet_id = call("POST", "/api/wallets", {"merchantId": other_id}, 201)["id"]
    call("POST", "/api/transactions", {"reference": "CROSS-" + run,
         "merchantId": merchant_id, "walletId": other_wallet_id, "amount": 10,
         "channel": "MOBILE"}, 409)
    review_ref = "E2E-REVIEW-" + run
    review_payment = call("POST", "/api/transactions", {"reference": review_ref,
         "merchantId": other_id, "walletId": other_wallet_id, "amount": 6000,
         "channel": "CARD"}, 202)
    assert review_payment["status"] == "PENDING_REVIEW"
    assert call("POST", f"/api/transactions/{review_ref}/approve", {})["status"] == "COMPLETED"
    call("POST", f"/api/wallets/{other_wallet_id}/debit", {"amount": 6000,
         "reason": "WITHDRAWAL", "referenceId": "test-withdrawal", "idempotencyKey": "withdraw-" + run})
    call("POST", f"/api/transactions/{review_ref}/refunds", {"amount": 100,
         "reason": "Insufficient balance test", "idempotencyKey": "unfunded-" + run}, 422)
    call("POST", "/api/wallets", {"merchantId": merchant_id}, 409)
    call("POST", f"/api/wallets/{wallet_id}/debit", {"amount": 1, "reason": "WITHDRAWAL",
        "idempotencyKey": "empty-" + run}, 422)
    product = call("POST", "/api/loans/products", {"code": "E2E-" + run,
        "name": "Test loan", "minAmount": 100, "maxAmount": 1000,
        "repaymentRate": 0.1, "active": True}, 201)
    product_id = product["id"]
    call("POST", "/api/loans", {"merchantId": merchant_id, "walletId": wallet_id,
        "productId": product_id, "requestedAmount": 2000}, 400)
    first_ref = "E2E-PAY-" + run
    payment = call("POST", "/api/transactions", {"reference": first_ref,
        "merchantId": merchant_id, "walletId": wallet_id, "amount": 1000,
        "channel": "MOBILE", "customerPhone": "5551234"}, 201)
    assert payment["status"] == "COMPLETED", payment
    assert money(call("GET", f"/api/wallets/{wallet_id}")["balance"]) == 1000
    assert call("POST", "/api/transactions", {"reference": first_ref,
        "merchantId": merchant_id, "walletId": wallet_id, "amount": 1000,
        "channel": "MOBILE", "customerPhone": "5551234"}, 201)["reference"] == first_ref
    call("POST", "/api/transactions", {"reference": first_ref,
         "merchantId": merchant_id, "walletId": wallet_id, "amount": 1000,
         "channel": "MOBILE", "customerPhone": "9990000"}, 409)
    assert money(call("GET", f"/api/wallets/{wallet_id}")["balance"]) == 1000
    score = until("Kafka score", lambda: call("GET", "/api/scores"),
                  lambda scores: any(s["merchantId"] == merchant_id for s in scores))
    score = next(s for s in score if s["merchantId"] == merchant_id)
    assert score["maxEligibleAmount"] >= 300
    score = call("POST", f"/api/scores/{merchant_id}/recompute", {})
    assert money(score["features"]["monthlyRevenue"]) == 1000
    loan = call("POST", "/api/loans", {"merchantId": merchant_id, "walletId": wallet_id,
        "productId": product_id, "requestedAmount": 300}, 201)
    loan_id = loan["id"]
    call("DELETE", f"/api/loans/products/{product_id}", expected=409)
    loan = call("PATCH", f"/api/loans/{loan_id}/decision",
        {"decidedBy": "e2e-analyst", "decision": "MANUAL_APPROVED", "comment": "Test approval"})
    assert loan["status"] == "DISBURSED", loan
    assert money(call("GET", f"/api/wallets/{wallet_id}")["balance"]) == 1300
    second_ref = "E2E-PAY2-" + run
    payment2 = call("POST", "/api/transactions", {"reference": second_ref,
        "merchantId": merchant_id, "walletId": wallet_id, "amount": 200,
        "channel": "QR_CODE"}, 201)
    assert payment2["status"] == "COMPLETED"
    loan = until("automatic loan repayment", lambda: call("GET", f"/api/loans/{loan_id}"),
                 lambda item: money(item["amountRepaid"]) == 20)
    assert loan["status"] == "IN_REPAYMENT", loan
    assert money(call("GET", f"/api/wallets/{wallet_id}")["balance"]) == 1480
    refund = call("POST", f"/api/transactions/{second_ref}/refunds", {"amount": 100,
        "reason": "Customer return", "idempotencyKey": "refund-" + run}, 201)
    assert refund["status"] == "DONE"
    assert money(call("GET", f"/api/wallets/{wallet_id}")["balance"]) == 1380
    score = until("net score after refund", lambda: call("GET", f"/api/scores/{merchant_id}"),
                  lambda item: money(item["features"]["monthlyRevenue"]) == 1100)
    assert score["features"]["transactionCount30d"] == 2
    notices = until("notification delivery", lambda: call("GET", f"/api/notifications?recipientId={merchant_id}"),
                    lambda items: len(items) >= 2)
    assert notices[0]["status"] in ("SENT", "READ")
    blocked = call("POST", "/api/fraud/blacklist", {"nationalId": merchant_data["nationalId"],
        "reason": "E2E fraud check", "addedBy": "e2e-test"}, 201)
    assert call("GET", f"/api/fraud/blacklist/check?nationalId={merchant_data['nationalId']}") is True
    blocked_ref = "E2E-BLOCK-" + run
    blocked_payment = call("POST", "/api/transactions", {"reference": blocked_ref,
        "merchantId": merchant_id, "walletId": wallet_id, "amount": 50,
        "channel": "CARD", "nationalId": merchant_data["nationalId"]}, 201)
    assert blocked_payment["status"] == "FAILED" and blocked_payment["fraudDecision"] == "BLOCK"
    assert money(call("GET", f"/api/wallets/{wallet_id}")["balance"]) == 1380
    call("DELETE", f"/api/fraud/blacklist/{blocked['id']}", expected=204)
    print(f"PASS: merchant={merchant_id}, wallet={wallet_id}, loan={loan_id}, "
          f"payments=2, repayment=20.00, notifications={len(notices)}")


if __name__ == "__main__":
    main()

"""Check merchant KYC file upload, persistence, download and ownership."""
import json
import sys
import uuid
import urllib.error
import urllib.request
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))

from rbac_smoke import API, OPENER, TOKENS, call, token


def raw(method, path, username, body=None, content_type=None):
    headers = {"Authorization": "Bearer " + TOKENS[username]}
    if content_type: headers["Content-Type"] = content_type
    request = urllib.request.Request(API + path, body, method=method, headers=headers)
    try:
        with OPENER.open(request, timeout=30) as response:
            return response.status, response.read()
    except urllib.error.HTTPError as error:
        if error.code == 401:
            token(username)
            return raw(method, path, username, body, content_type)
        return error.code, error.read()


def multipart(file_name, content):
    boundary = "----microfin-" + uuid.uuid4().hex
    body = (f"--{boundary}\r\nContent-Disposition: form-data; name=\"type\"\r\n\r\n"
            "NATIONAL_ID\r\n"
            f"--{boundary}\r\nContent-Disposition: form-data; name=\"file\"; "
            f"filename=\"{file_name}\"\r\nContent-Type: application/pdf\r\n\r\n").encode()
    body += content + f"\r\n--{boundary}--\r\n".encode()
    return body, "multipart/form-data; boundary=" + boundary


def main():
    token("demo-merchant")
    token("demo-admin")
    profile = call("GET", "/api/me/profile", "demo-merchant")
    content = b"%PDF-1.4\n1 0 obj <<>> endobj\n%%EOF\n"
    body, media_type = multipart("evidence.pdf", content)
    status, raw_body = raw("POST", "/api/me/documents/upload", "demo-merchant", body, media_type)
    assert status == 200, f"upload returned {status}: {raw_body[:300]}"
    document = json.loads(raw_body)
    assert document["merchantId"] == profile["id"]
    assert document["storagePath"].startswith("kyc/")
    path = f"/api/me/documents/{document['id']}/download"
    status, received = raw("GET", path, "demo-merchant")
    assert status == 200 and received == content, (status, len(received))
    staff_path = f"/api/merchants/{profile['id']}/documents/{document['id']}/download"
    status, received = raw("GET", staff_path, "demo-admin")
    assert status == 200 and received == content
    status, _ = raw("GET", staff_path, "demo-merchant")
    assert status == 403
    wrong_owner = f"/api/merchants/999999/documents/{document['id']}/download"
    status, _ = raw("GET", wrong_owner, "demo-admin")
    assert status == 404
    bad_body, bad_type = multipart("malware.exe", b"not a document")
    status, _ = raw("POST", "/api/me/documents/upload", "demo-merchant", bad_body, bad_type)
    assert status == 400
    print(f"PASS: merchant file upload/download, staff review and ownership for document {document['id']}")


if __name__ == "__main__":
    main()

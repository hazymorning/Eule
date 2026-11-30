"""Onboard the throwaway prototype instance and store its tokens next to this script's output."""

import json
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

BASE = sys.argv[1]
OUT = sys.argv[2]
CLIENT_ID = BASE + "/"


def call(method, path, body=None, form=None, token=None):
    headers = {}
    data = None
    if token:
        headers["Authorization"] = f"Bearer {token}"
    if form is not None:
        data = urllib.parse.urlencode(form).encode()
        headers["Content-Type"] = "application/x-www-form-urlencoded"
    elif body is not None:
        data = json.dumps(body).encode()
        headers["Content-Type"] = "application/json"
    req = urllib.request.Request(BASE + path, data=data, headers=headers, method=method)
    with urllib.request.urlopen(req, timeout=30) as resp:
        return json.loads(resp.read() or b"null")


for _ in range(120):
    try:
        steps = call("GET", "/api/onboarding")
        break
    except (urllib.error.URLError, ConnectionError, OSError):
        time.sleep(1)
print("steps", steps)
user = call("POST", "/api/onboarding/users", {
    "client_id": CLIENT_ID, "name": "Proto", "username": "proto",
    "password": "proto-password-1", "language": "en"})
tokens = call("POST", "/auth/token", form={
    "grant_type": "authorization_code", "code": user["auth_code"], "client_id": CLIENT_ID})
access = tokens["access_token"]
call("POST", "/api/onboarding/core_config", {}, token=access)
call("POST", "/api/onboarding/analytics", {}, token=access)
call("POST", "/api/onboarding/integration", {"client_id": CLIENT_ID, "redirect_uri": CLIENT_ID}, token=access)
json.dump({"client_id": CLIENT_ID, **tokens}, open(OUT, "w"))
print("onboarded; expires_in", tokens.get("expires_in"))

"""Onboard the throwaway instance: owner with TOTP, a non-admin second user.

Standard library plus the repository's connection.py (imported, not changed).
Writes state.json (tokens of the onboarding session, the TOTP secret) next to this file.
"""

import base64
import hashlib
import hmac
import importlib.util
import json
import struct
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path

HERE = Path(__file__).resolve().parent
spec = importlib.util.spec_from_file_location("connection", HERE / "connection_snapshot.py")
connection = importlib.util.module_from_spec(spec)
spec.loader.exec_module(connection)

BASE = "http://127.0.0.1:8143"
OWNER = ("owner", "owner-test-password")
KID = ("kid", "kid-test-password")


def http(method, path, *, json_body=None, form=None, token=None):
    headers, data = {}, None
    if token:
        headers["Authorization"] = f"Bearer {token}"
    if form is not None:
        data = urllib.parse.urlencode(form).encode()
        headers["Content-Type"] = "application/x-www-form-urlencoded"
    elif json_body is not None:
        data = json.dumps(json_body).encode()
        headers["Content-Type"] = "application/json"
    request = urllib.request.Request(BASE + path, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(request, timeout=30) as response:
            body = response.read()
            return response.status, (json.loads(body) if body[:1] in (b"{", b"[") else body.decode())
    except urllib.error.HTTPError as error:
        body = error.read()
        return error.code, (json.loads(body) if body[:1] in (b"{", b"[") else body.decode())


def totp(secret: str, at: float | None = None) -> str:
    key = base64.b32decode(secret + "=" * (-len(secret) % 8))
    counter = int((at or time.time()) // 30)
    digest = hmac.new(key, struct.pack("!Q", counter), hashlib.sha1).digest()
    offset = digest[-1] & 0x0F
    value = struct.unpack("!I", digest[offset:offset + 4])[0] & 0x7FFFFFFF
    return f"{value % 1_000_000:06d}"


def main():
    for _ in range(240):
        try:
            status, body = http("GET", "/api/onboarding")
            if status == 200:
                break
        except OSError:
            pass
        time.sleep(1)
    else:
        sys.exit("instance did not answer")
    client_id = f"{BASE}/"
    status, body = http("POST", "/api/onboarding/users", json_body={
        "client_id": client_id, "name": "Owner", "username": OWNER[0],
        "password": OWNER[1], "language": "en"})
    print("onboarding users", status)
    status, tokens = http("POST", "/auth/token", form={
        "grant_type": "authorization_code", "code": body["auth_code"], "client_id": client_id})
    token = tokens["access_token"]
    for step, payload in (("core_config", {}), ("analytics", {}),
                          ("integration", {"client_id": client_id, "redirect_uri": client_id})):
        print("onboarding", step, http("POST", f"/api/onboarding/{step}", json_body=payload, token=token)[0])
    # Name the home so discovery shows a real name.
    with connection.WebSocket(BASE, token) as socket:
        socket.command({"type": "config/core/update", "location_name": "Haus am See"})
        kid = socket.command({"type": "config/auth/create", "name": "Kid", "group_ids": ["system-users"]})
        socket.command({"type": "config/auth_provider/homeassistant/create",
                        "user_id": kid["user"]["id"], "username": KID[0], "password": KID[1]})
        form = socket.command({"type": "auth/setup_mfa", "mfa_module_id": "totp"})
        secret = form["description_placeholders"]["code"]
        done = socket.command({"type": "auth/setup_mfa", "flow_id": form["flow_id"],
                               "user_input": {"code": totp(secret)}})
        print("totp setup", done["type"])
    (HERE / "state.json").write_text(json.dumps({
        "onboarding_access_token": token, "onboarding_refresh_token": tokens["refresh_token"],
        "onboarding_client_id": client_id, "totp_secret": secret}))


if __name__ == "__main__":
    main()

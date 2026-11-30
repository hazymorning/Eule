"""Probe the sign-in rules option 2 relies on, against Home Assistant 2026.11.3.

The Host header stands in for the address the phone used, so one container can play an
internal address, an external name, a Tailscale address and a public IP.
"""

from __future__ import annotations

import base64
import hashlib
import secrets
import time

from hass import PASSWORD, USERNAME, WebSocket, request

APP = "io.github.hazymorning.zuhause"


def pkce() -> tuple[str, str]:
    verifier = secrets.token_urlsafe(48)[:64]
    challenge = base64.urlsafe_b64encode(hashlib.sha256(verifier.encode()).digest()).decode().rstrip("=")
    return verifier, challenge


def sign_in(host: str, client_id: str, redirect_uri: str, challenge: str | None = None) -> tuple[int, object]:
    """What the authorize page does in the web view: start the flow, submit the account."""
    body = {"client_id": client_id, "handler": ["homeassistant", None], "redirect_uri": redirect_uri}
    if challenge:
        body |= {"code_challenge": challenge, "code_challenge_method": "S256"}
    status, flow = request("POST", "/auth/login_flow", body=body, host=host)
    if status != 200:
        return status, flow
    status, result = request("POST", f"/auth/login_flow/{flow['flow_id']}", host=host,
                             body={"client_id": client_id, "username": USERNAME, "password": PASSWORD})
    return status, (result.get("result") if isinstance(result, dict) and result.get("type") == "create_entry" else result)


def exchange(host: str, client_id: str, code: str, verifier: str | None) -> tuple[int, dict]:
    form = {"grant_type": "authorization_code", "code": code, "client_id": client_id}
    if verifier:
        form["code_verifier"] = verifier
    return request("POST", "/auth/token", form=form, host=host)


def refresh(host: str, client_id: str, refresh_token: str) -> tuple[int, dict]:
    return request("POST", "/auth/token", host=host,
                   form={"grant_type": "refresh_token", "refresh_token": refresh_token, "client_id": client_id})


def show(label: str, status: int, body: object) -> None:
    if isinstance(body, dict):
        body = {k: (v[:12] + "…" if isinstance(v, str) and len(v) > 40 else v) for k, v in body.items()}
    print(f"{label:<78} -> {status} {body}")


print("== 1. Which client id / redirect pairs complete a sign-in (no hosted page anywhere) ==")
cases = [
    ("internal IP, client id = origin + package path", "192.168.1.10:8123",
     f"http://192.168.1.10:8123/{APP}", f"http://192.168.1.10:8123/{APP}"),
    ("internal IP, client id = bare origin (what HA's own frontend uses)", "192.168.1.10:8123",
     "http://192.168.1.10:8123/", "http://192.168.1.10:8123/?auth_callback=1"),
    ("mDNS name", "homeassistant.local:8123",
     f"http://homeassistant.local:8123/{APP}", f"http://homeassistant.local:8123/{APP}"),
    ("external name over https", "ha.example.com",
     f"https://ha.example.com/{APP}", f"https://ha.example.com/{APP}"),
    ("Tailscale 100.64/10 IP, client id = origin (request netloc rule)", "100.101.102.103:8123",
     f"http://100.101.102.103:8123/{APP}", f"http://100.101.102.103:8123/{APP}"),
    ("public IP, client id = origin (request netloc rule)", "203.0.113.5:8123",
     f"http://203.0.113.5:8123/{APP}", f"http://203.0.113.5:8123/{APP}"),
    ("public IP literal that is NOT the request netloc", "192.168.1.10:8123",
     f"http://203.0.113.5:8123/{APP}", f"http://203.0.113.5:8123/{APP}"),
    ("loopback client id, requested through a Tailscale IP", "100.101.102.103:8123",
     f"http://127.0.0.1/{APP}", f"http://127.0.0.1/{APP}"),
    ("custom-scheme redirect with an own-origin client id", "192.168.1.10:8123",
     f"http://192.168.1.10:8123/{APP}", "zuhause://sign-in"),
]
for label, host, client_id, redirect_uri in cases:
    status, result = sign_in(host, client_id, redirect_uri)
    show(label, status, "code issued" if status == 200 and isinstance(result, str) else result)

print()
print("== 2. PKCE (S256) on the authorization code ==")
host, client_id = "192.168.1.10:8123", f"http://192.168.1.10:8123/{APP}"
verifier, challenge = pkce()
_, code = sign_in(host, client_id, client_id, challenge)
show("exchange without code_verifier", *exchange(host, client_id, code, None))
show("  the same code again, now with the right verifier (a failed try burns it)",
     *exchange(host, client_id, code, verifier))
verifier, challenge = pkce()
_, code = sign_in(host, client_id, client_id, challenge)
show("exchange with a wrong code_verifier", *exchange(host, client_id, code, pkce()[0]))
verifier, challenge = pkce()
_, code = sign_in(host, client_id, client_id, challenge)
show("exchange under another client id", *exchange(host, f"http://192.168.1.10:8123/", code, verifier))
verifier, challenge = pkce()
_, code = sign_in(host, client_id, client_id, challenge)
status, tokens = exchange(host, client_id, code, verifier)
show("exchange with the right code_verifier", status, tokens)
show("same code a second time", *exchange(host, client_id, code, verifier))
access, refresh_token = tokens["access_token"], tokens["refresh_token"]

print()
print("== 3. Refresh through another address, same client id ==")
show("refresh via external name ha.example.com", *refresh("ha.example.com", client_id, refresh_token))
show("refresh via 127.0.0.1", *refresh("127.0.0.1:8123", client_id, refresh_token))
show("refresh with a different client id", *refresh("ha.example.com", f"http://192.168.1.10:8123/", refresh_token))
show("refresh without client id", *request("POST", "/auth/token", form={
    "grant_type": "refresh_token", "refresh_token": refresh_token}))

print()
print("== 4. Why a non-local IP literal must not become the client id ==")
host = "100.101.102.103:8123"
tail_id = f"http://100.101.102.103:8123/{APP}"
v, c = pkce()
_, code = sign_in(host, tail_id, tail_id, c)
status, tail_tokens = exchange(host, tail_id, code, v)
show("sign-in via Tailscale IP, client id = that origin", status, tail_tokens)
show("  later refresh via internal 192.168.1.10", *refresh("192.168.1.10:8123", tail_id, tail_tokens["refresh_token"]))
show("  later refresh via the same Tailscale IP", *refresh(host, tail_id, tail_tokens["refresh_token"]))
loop_id = f"http://127.0.0.1/{APP}"
v, c = pkce()
_, code = sign_in(host, loop_id, loop_id, c)
status, loop_tokens = exchange(host, loop_id, code, v)
show("sign-in via Tailscale IP, loopback client id", status, loop_tokens)
show("  later refresh via internal 192.168.1.10", *refresh("192.168.1.10:8123", loop_id, loop_tokens["refresh_token"]))
for t in (tail_tokens, loop_tokens):
    request("POST", "/auth/revoke", form={"token": t["refresh_token"]})

print()
print("== 5. WebSocket with the access token, then revoke ==")
ws = WebSocket()
print("server:", ws.receive())
ws.send({"type": "auth", "access_token": access})
print("server:", ws.receive())
config = ws.command({"type": "get_config"})["result"]
print("get_config:", {k: config[k] for k in ("location_name", "internal_url", "external_url", "version")})
tokens_list = ws.command({"type": "auth/refresh_tokens"})["result"]
mine = [t for t in tokens_list if t.get("is_current")][0]
print("our refresh token as Home Assistant lists it:",
      {k: mine.get(k) for k in ("client_id", "client_name", "type", "expire_at", "last_used_ip")})
started = time.monotonic()
print("POST /auth/revoke ->", request("POST", "/auth/revoke", form={"token": refresh_token})[0])
ws.sock.settimeout(5)
try:
    closed = ws.receive()
except (ConnectionError, OSError) as error:
    closed = f"socket ended: {error!r}"
print(f"open WebSocket after revoke: {closed} within {1000 * (time.monotonic() - started):.0f} ms")
show("refresh after revoke", *refresh("192.168.1.10:8123", client_id, refresh_token))
ws = WebSocket()
ws.receive()
ws.send({"type": "auth", "access_token": access})
print("old access token on a new WebSocket:", ws.receive())
print("POST /auth/revoke with an unknown token ->", request("POST", "/auth/revoke", form={"token": "nonsense"})[0])

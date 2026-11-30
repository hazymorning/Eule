"""Sign-in prototype for option 1: system browser + loopback redirect + PKCE.

Runs against a throwaway Home Assistant 2026.11.3. The "browser" part does exactly
what the authorize page does (frontend 20261028.8, src/data/auth.ts): create the
login flow with client_id, redirect_uri and code_challenge, submit the password,
then document.location.assign(redirect_uri + "?code=..&state=..").
The listener mirrors the proposed Kotlin LoopbackRedirect (option-1.md §3.3): 127.0.0.1, ephemeral
port, one accepted request with the right state, 302 to the app's own scheme.

usage: flow.py <base> <other-address-of-same-server>
"""

import asyncio
import base64
import hashlib
import json
import secrets
import socket
import sys
import threading
import time
import urllib.error
import urllib.parse
import urllib.request

import aiohttp

BASE = sys.argv[1]
ALT = sys.argv[2]
USER, PASSWORD = "proto", "proto-password-1"
APP_RETURN = "io.github.hazymorning.zuhause:/signed-in"


def log(*parts):
    print(*parts, flush=True)


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None


OPENER = urllib.request.build_opener(NoRedirect)


def http(method, url, form=None, body=None, token=None):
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
    req = urllib.request.Request(url, data=data, headers=headers, method=method)
    try:
        with OPENER.open(req, timeout=30) as resp:
            raw = resp.read()
            return resp.status, dict(resp.headers), raw
    except urllib.error.HTTPError as err:
        return err.code, dict(err.headers), err.read()


def js(raw):
    try:
        return json.loads(raw or b"null")
    except ValueError:
        return raw[:120]


class LoopbackRedirect:
    """One-shot loopback listener on 127.0.0.1 with an ephemeral port."""

    def __init__(self):
        self.sock = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
        self.sock.bind(("127.0.0.1", 0))
        self.sock.listen(4)
        self.sock.settimeout(1.0)
        self.port = self.sock.getsockname()[1]
        self.uri = f"http://127.0.0.1:{self.port}/"
        self.rejected = []

    def await_code(self, state, timeout_s):
        deadline = time.monotonic() + timeout_s
        try:
            while time.monotonic() < deadline:
                try:
                    conn, _ = self.sock.accept()
                except socket.timeout:
                    continue
                with conn:
                    conn.settimeout(5)
                    head = b""
                    while b"\r\n\r\n" not in head and len(head) < 8192:
                        chunk = conn.recv(1024)
                        if not chunk:
                            break
                        head += chunk
                    line = head.split(b"\r\n", 1)[0].decode("latin-1")
                    parts = line.split(" ")
                    target = parts[1] if len(parts) == 3 and parts[0] == "GET" else ""
                    url = urllib.parse.urlsplit(target)
                    query = urllib.parse.parse_qs(url.query)
                    got_state = query.get("state", [None])[0]
                    code = query.get("code", [None])[0]
                    if url.path != "/" or code is None or got_state is None or not secrets.compare_digest(got_state, state):
                        self.rejected.append(line)
                        conn.sendall(b"HTTP/1.1 400 Bad Request\r\nContent-Length: 0\r\nConnection: close\r\n\r\n")
                        continue
                    body = b"<!doctype html><title>Zuhause</title><p>Signed in.</p>"
                    conn.sendall(
                        b"HTTP/1.1 302 Found\r\n"
                        + f"Location: {APP_RETURN}\r\n".encode()
                        + b"Cache-Control: no-store\r\nReferrer-Policy: no-referrer\r\n"
                        + b"Content-Type: text/html; charset=utf-8\r\n"
                        + f"Content-Length: {len(body)}\r\n".encode()
                        + b"Connection: close\r\n\r\n" + body)
                    return code, query
            return None, None
        finally:
            self.sock.close()


def pkce():
    verifier = base64.urlsafe_b64encode(secrets.token_bytes(32)).decode().rstrip("=")
    challenge = base64.urlsafe_b64encode(hashlib.sha256(verifier.encode()).digest()).decode().rstrip("=")
    return verifier, challenge


def browser_login(base, client_id, redirect_uri, state, challenge=None):
    """What the authorize page does. Returns (status, json) of the final step."""
    q = {"response_type": "code", "client_id": client_id, "redirect_uri": redirect_uri, "state": state}
    if challenge:
        q |= {"code_challenge": challenge, "code_challenge_method": "S256"}
    status, _, page = http("GET", f"{base}/auth/authorize?" + urllib.parse.urlencode(q))
    assert status == 200 and b"authorize" in page, (status, page[:80])
    body = {"client_id": client_id, "handler": ["homeassistant", None], "redirect_uri": redirect_uri}
    if challenge:
        body |= {"code_challenge": challenge, "code_challenge_method": "S256"}
    status, _, raw = http("POST", f"{base}/auth/login_flow", body=body)
    flow = js(raw)
    if status != 200:
        return status, flow
    status, _, raw = http("POST", f"{base}/auth/login_flow/{flow['flow_id']}",
                          body={"username": USER, "password": PASSWORD, "client_id": client_id})
    return status, js(raw)


def browser_navigate(redirect_uri, code, state):
    """document.location.assign(...) as in redirectWithAuthCode()."""
    url = redirect_uri + "?" + f"code={urllib.parse.quote(code)}&state={urllib.parse.quote(state)}"
    return http("GET", url)


async def ws_auth(base, access_token):
    ws_url = base.replace("http", "ws", 1) + "/api/websocket"
    session = aiohttp.ClientSession()
    ws = await session.ws_connect(ws_url)
    hello = await ws.receive_json()
    await ws.send_json({"type": "auth", "access_token": access_token})
    answer = await ws.receive_json()
    return session, ws, hello, answer


async def ws_call(ws, msg_id, payload):
    await ws.send_json({"id": msg_id, **payload})
    while True:
        msg = await ws.receive_json()
        if msg.get("id") == msg_id:
            return msg


async def notifications(access_token):
    session, ws, _, _ = await ws_auth(BASE, access_token)
    try:
        await ws.send_json({"id": 1, "type": "persistent_notification/subscribe"})
        seen = {}
        deadline = time.monotonic() + 2
        while time.monotonic() < deadline:
            try:
                msg = await asyncio.wait_for(ws.receive_json(), 0.5)
            except asyncio.TimeoutError:
                continue
            if msg.get("type") == "event":
                seen.update(msg["event"].get("notifications", {}))
        return {k: v.get("title") for k, v in seen.items()}
    finally:
        await ws.close()
        await session.close()


async def main():
    log("== metadata")
    status, _, raw = http("GET", f"{BASE}/.well-known/oauth-authorization-server")
    meta = js(raw)
    log(status, {k: meta.get(k) for k in ("code_challenge_methods_supported", "revocation_endpoint", "token_endpoint_auth_methods_supported")})
    status, _, raw = http("GET", f"{BASE}/auth/providers")
    log("providers (unauthenticated)", status, js(raw))

    log("== happy path: loopback + state + PKCE")
    listener = LoopbackRedirect()
    client_id = listener.uri
    state = secrets.token_urlsafe(24)
    verifier, challenge = pkce()
    result = {}
    t = threading.Thread(target=lambda: result.update(zip(("code", "query"), listener.await_code(state, 60))))
    t.start()
    t0 = time.monotonic()
    status, step = browser_login(BASE, client_id, listener.uri, state, challenge)
    log("login flow final step", status, step.get("type"), "result present" if step.get("result") else step)
    # A stray request from another app with a wrong state must not end the wait.
    stray = http("GET", listener.uri + "?code=fake&state=wrong")[0]
    nav_status, nav_headers, _ = browser_navigate(listener.uri, step["result"], state)
    t.join()
    log("stray request answered", stray, "; browser got", nav_status, "Location:", nav_headers.get("Location"))
    log("listener received code", result["code"] == step["result"], "in", round((time.monotonic() - t0) * 1000), "ms; rejected", listener.rejected)
    status, headers, raw = http("POST", f"{BASE}/auth/token", form={
        "grant_type": "authorization_code", "code": result["code"], "client_id": client_id, "code_verifier": verifier})
    tokens = js(raw)
    log("token exchange", status, sorted(tokens), "expires_in", tokens.get("expires_in"), "Cache-Control", headers.get("Cache-Control"))
    payload = json.loads(base64.urlsafe_b64decode(tokens["access_token"].split(".")[1] + "=="))
    log("access token claims", sorted(payload), "lifetime", payload["exp"] - payload["iat"], "s")

    status, _, raw = http("POST", f"{BASE}/auth/token", form={
        "grant_type": "authorization_code", "code": result["code"], "client_id": client_id, "code_verifier": verifier})
    log("same code again", status, js(raw))

    session, ws, hello, answer = await ws_auth(BASE, tokens["access_token"])
    log("websocket", hello, answer["type"])
    config = await ws_call(ws, 2, {"type": "get_config"})
    log("get_config", {k: config["result"].get(k) for k in ("location_name", "internal_url", "external_url", "version", "state")})
    listing = await ws_call(ws, 3, {"type": "auth/refresh_tokens"})
    mine = [r for r in listing["result"] if r["client_id"] == client_id]
    log("refresh token record", {k: mine[0][k] for k in ("client_id", "client_name", "type", "expire_at", "last_used_ip")})

    log("== refresh through the other address of the same server")
    status, _, raw = http("POST", f"{ALT}/auth/token", form={
        "grant_type": "refresh_token", "refresh_token": tokens["refresh_token"], "client_id": client_id})
    refreshed = js(raw)
    log("refresh via", ALT, status, sorted(refreshed) if status == 200 else refreshed)
    s2, ws2, _, answer2 = await ws_auth(ALT, refreshed["access_token"])
    log("websocket via other address with refreshed access token", answer2["type"])
    async def dismiss():
        await ws_call(ws2, next_id(), {"type": "call_service", "domain": "persistent_notification",
                                       "service": "dismiss", "service_data": {"notification_id": "http-login"}})

    counter = iter(range(100, 1000))
    next_id = lambda: next(counter)  # noqa: E731

    log("== what the server shows its owner after a refused request")
    await dismiss()
    log("notifications at start", await notifications(refreshed["access_token"]))
    status, _, raw = http("POST", f"{BASE}/auth/token", form={
        "grant_type": "refresh_token", "refresh_token": tokens["refresh_token"], "client_id": "http://127.0.0.1:1/"})
    log("refresh with another client_id", status, js(raw), "-> notifications", await notifications(refreshed["access_token"]))
    await dismiss()
    status, _, raw = http("POST", f"{BASE}/auth/token", form={
        "grant_type": "refresh_token", "refresh_token": tokens["refresh_token"]})
    log("refresh without client_id", status, js(raw), "-> notifications", await notifications(refreshed["access_token"]))
    await dismiss()
    s3, ws3, _, bad = await ws_auth(BASE, "not-a-token")
    await ws3.close()
    await s3.close()
    log("websocket with an invalid access token", bad, "-> notifications", await notifications(refreshed["access_token"]))
    await dismiss()
    status, _, raw = http("POST", f"{BASE}/auth/token", form={
        "grant_type": "refresh_token", "refresh_token": "unknown", "client_id": client_id})
    log("refresh with an unknown refresh token", status, js(raw), "-> notifications", await notifications(refreshed["access_token"]))
    await dismiss()

    log("== negative cases")

    for label, cid, ruri, with_pkce in (
        ("redirect on another loopback port, no PKCE", "http://127.0.0.1:40001/", "http://127.0.0.1:40002/", False),
        ("redirect on another loopback port, PKCE", "http://127.0.0.1:40001/", "http://127.0.0.1:40002/", True),
        ("custom-scheme redirect", "http://127.0.0.1:40001/", "io.github.hazymorning.zuhause:/signed-in", True),
        ("client_id localhost", "http://localhost:40003/", "http://localhost:40003/", True),
        ("client_id [::1]", "http://[::1]:40004/", "http://[::1]:40004/", True),
    ):
        status, step = browser_login(BASE, cid, ruri, secrets.token_urlsafe(8), pkce()[1] if with_pkce else None)
        log(label, "->", status, step.get("type") if isinstance(step, dict) and "type" in step else step)

    v2, c2 = pkce()
    l2 = "http://127.0.0.1:40005/"
    _, step = browser_login(BASE, l2, l2, "s", c2)
    status, _, raw = http("POST", f"{BASE}/auth/token", form={"grant_type": "authorization_code", "code": step["result"], "client_id": l2})
    log("exchange without code_verifier", status, js(raw))
    _, step = browser_login(BASE, l2, l2, "s", c2)
    status, _, raw = http("POST", f"{BASE}/auth/token", form={"grant_type": "authorization_code", "code": step["result"], "client_id": l2, "code_verifier": pkce()[0]})
    log("exchange with a wrong code_verifier", status, js(raw))

    log("== sign-out: revoke")
    status, _, raw = http("POST", f"{BASE}/auth/revoke", form={"token": tokens["refresh_token"]})
    log("revoke", status, raw)
    try:
        closed = await asyncio.wait_for(ws2.receive(), 5)
        log("open websocket after revoke", closed.type.name, closed.data, closed.extra)
    except asyncio.TimeoutError:
        log("open websocket after revoke: still open after 5 s")
    status, _, raw = http("POST", f"{BASE}/auth/token", form={
        "grant_type": "refresh_token", "refresh_token": tokens["refresh_token"], "client_id": client_id})
    log("refresh after revoke", status, js(raw))
    status, _, raw = http("POST", f"{BASE}/auth/revoke", form={"token": tokens["refresh_token"]})
    log("revoke again (idempotent)", status)
    for s, w in ((session, ws), (s2, ws2)):
        await w.close()
        await s.close()


asyncio.run(main())

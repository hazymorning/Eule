"""Prototype of the native sign-in: drive /auth/login_flow from its schema, then the token lifecycle.

Every step is rendered generically from data_schema (as a native screen would), answered by a
scripted "user", and logged. Tokens are redacted in the log. Runs scenarios against the throwaway
instance on 127.0.0.1:8143 only.
"""

import base64
import hashlib
import importlib.util
import json
import os
import secrets
import time
from pathlib import Path

HERE = Path(__file__).resolve().parent
spec = importlib.util.spec_from_file_location("setup_instance", HERE / "setup_instance.py")
setup = importlib.util.module_from_spec(spec)
spec.loader.exec_module(setup)
http, totp, BASE, connection = setup.http, setup.totp, setup.BASE, setup.connection
STATE = json.loads((HERE / "state.json").read_text())

CLIENT_ID = "https://github.com/hazymorning/Eule"
LOG: list[dict] = []


def redact(value):
    if isinstance(value, dict):
        return {k: ("<redacted %d chars>" % len(v) if k in ("access_token", "refresh_token", "result", "password", "code_verifier") and isinstance(v, str) else redact(v)) for k, v in value.items()}
    if isinstance(value, list):
        return [redact(v) for v in value]
    return value


def log(event, **fields):
    entry = {"event": event, **redact(fields)}
    LOG.append(entry)
    print(json.dumps(entry, ensure_ascii=False))


def render(step):
    """What the native screen would show for one step: one control per field."""
    if step["type"] != "form":
        return {"type": step["type"], "reason": step.get("reason")}
    controls = []
    for field in step["data_schema"]:
        control = {"name": field["name"], "required": field.get("required", False)}
        if field["type"] == "string":
            control["control"] = {"password": "secure text", "code": "one-time code"}.get(field["name"], "text")
        elif field["type"] == "select":
            control["control"] = "choice"
            control["options"] = [label for _, label in field["options"]]
        else:
            control["control"] = f"generic {field['type']}"
        controls.append(control)
    return {"step_id": step["step_id"], "controls": controls, "errors": step.get("errors"),
            "placeholders": step.get("description_placeholders")}


def pkce():
    verifier = base64.urlsafe_b64encode(os.urandom(32)).decode().rstrip("=")
    challenge = base64.urlsafe_b64encode(hashlib.sha256(verifier.encode()).digest()).decode().rstrip("=")
    return verifier, challenge


def sign_in(provider_type, answer, *, client_id=CLIENT_ID, redirect_uri=None, use_pkce=True):
    """Run one login flow to the end; answer(step) returns the user input for a form step."""
    status, providers = http("GET", "/auth/providers")
    log("providers", status=status, body=providers)
    provider = next(p for p in providers["providers"] if p["type"] == provider_type)
    verifier, challenge = pkce()
    body = {"client_id": client_id, "handler": [provider["type"], provider["id"]],
            "redirect_uri": redirect_uri or client_id}
    if use_pkce:
        body |= {"code_challenge": challenge, "code_challenge_method": "S256"}
    started = time.monotonic()
    status, step = http("POST", "/auth/login_flow", json_body=body)
    log("flow created", status=status, rendered=render(step) if status == 200 else step)
    while status == 200 and step["type"] == "form":
        user_input = answer(step)
        status, step = http("POST", f"/auth/login_flow/{step['flow_id']}",
                            json_body={"client_id": client_id, **user_input})
        log("step answered", status=status, sent=list(user_input), rendered=render(step) if status == 200 else step)
    if status != 200 or step["type"] != "create_entry":
        return None
    form = {"grant_type": "authorization_code", "code": step["result"], "client_id": client_id}
    if use_pkce:
        form["code_verifier"] = verifier
    status, tokens = http("POST", "/auth/token", form=form)
    log("code exchanged", status=status, body=tokens, flow_ms=round((time.monotonic() - started) * 1000))
    return tokens if status == 200 else None


def owner_with_mfa(wrong_codes=0):
    state = {"wrong": wrong_codes}

    def answer(step):
        names = [f["name"] for f in step["data_schema"]]
        if names == ["username", "password"]:
            return {"username": "owner", "password": "owner-test-password"}
        if names == ["code"]:
            if state["wrong"]:
                state["wrong"] -= 1
                return {"code": "000000"}
            return {"code": totp(STATE["totp_secret"])}
        raise AssertionError(names)
    return answer


def kid(step):
    return {"username": "kid", "password": "kid-test-password"}


def pick_kid(step):
    field = step["data_schema"][0]
    return {field["name"]: next(value for value, label in field["options"] if label == "Kid")}


def notifications():
    with connection.WebSocket(BASE, STATE["onboarding_access_token"]) as ws:
        return [n["title"] for n in ws.command({"type": "persistent_notification/get"})]


def lifecycle(tokens, who):
    access = tokens["access_token"]
    with connection.WebSocket(BASE, access) as ws:
        log("websocket", who=who, ha_version=getattr(ws, "ha_version", None),
            current_user={k: v for k, v in ws.command({"type": "auth/current_user"}).items() if k in ("name", "is_admin")},
            network_url=ws.command({"type": "network/url"}),
            get_config={k: v for k, v in ws.command({"type": "get_config"}).items() if k in ("location_name", "internal_url", "external_url")},
            refresh_tokens=[{k: t[k] for k in ("client_id", "client_name", "type", "is_current", "expire_at", "last_used_ip")}
                            for t in ws.command({"type": "auth/refresh_tokens"}) if t["is_current"]])
    status, refreshed = http("POST", "/auth/token", form={
        "grant_type": "refresh_token", "refresh_token": tokens["refresh_token"], "client_id": CLIENT_ID})
    log("refreshed", status=status, body=refreshed)
    ws = connection.WebSocket(BASE, refreshed["access_token"])
    ws.command({"type": "subscribe_events", "event_type": "state_changed"})
    status, body = http("POST", "/auth/revoke", form={"token": tokens["refresh_token"]})
    try:
        ws.receive(timeout=5)
        closed = "still open"
    except connection.HomeAssistantError as error:
        closed = str(error)
    log("revoked", status=status, open_websocket=closed)
    before = notifications()
    status, body = http("POST", "/auth/token", form={
        "grant_type": "refresh_token", "refresh_token": tokens["refresh_token"], "client_id": CLIENT_ID})
    log("refresh after revoke", status=status, body=body, new_notifications=[n for n in notifications() if n not in before] or notifications())


def main():
    log("scenario", name="owner, homeassistant provider, TOTP, one wrong code first")
    tokens = sign_in("homeassistant", owner_with_mfa(wrong_codes=1))
    lifecycle(tokens, "owner")

    log("scenario", name="kid, non-admin, no MFA")
    tokens = sign_in("homeassistant", kid)
    lifecycle(tokens, "kid")

    log("scenario", name="trusted_networks provider: pick a user")
    tokens = sign_in("trusted_networks", pick_kid)
    log("trusted_networks result", got_tokens=tokens is not None)

    log("scenario", name="MFA: five wrong codes")
    sign_in("homeassistant", owner_with_mfa(wrong_codes=5))

    log("scenario", name="client id variants")
    for client_id, redirect in (
        ("https://github.com/hazymorning/Eule", "eule://signed-in"),
        ("https://github.com/hazymorning/Eule", "https://example.org/done"),
        ("http://127.0.0.1/", "http://127.0.0.1/"),
        ("http://127.0.0.1:47123/", "http://127.0.0.1:47123/"),
        ("https://home-assistant.io/android", "homeassistant://auth-callback"),
    ):
        log("client id", client_id=client_id, redirect_uri=redirect)
        sign_in("homeassistant", kid, client_id=client_id, redirect_uri=redirect)

    log("scenario", name="without PKCE")
    sign_in("homeassistant", kid, use_pkce=False)

    log("scenario", name="wrong access token on the WebSocket")
    before = notifications()
    try:
        connection.WebSocket(BASE, "not-a-token")
    except connection.HomeAssistantError as error:
        log("websocket auth", result=str(error), new_notifications=[n for n in notifications() if n not in before] or notifications())

    (HERE / "native_sign_in.log.json").write_text(json.dumps(LOG, indent=1, ensure_ascii=False))


if __name__ == "__main__":
    main()

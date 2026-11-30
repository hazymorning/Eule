"""Finish setup after onboarding already ran: sign in as owner (no MFA yet), then the same steps."""
import json, importlib.util
from pathlib import Path
HERE = Path(__file__).resolve().parent
spec = importlib.util.spec_from_file_location("setup_instance", HERE / "setup_instance.py")
s = importlib.util.module_from_spec(spec); spec.loader.exec_module(s)
cid = s.BASE + "/"
st, flow = s.http("POST", "/auth/login_flow", json_body={"client_id": cid, "handler": ["homeassistant", None], "redirect_uri": cid})
st, res = s.http("POST", f"/auth/login_flow/{flow['flow_id']}", json_body={"client_id": cid, "username": s.OWNER[0], "password": s.OWNER[1]})
st, tokens = s.http("POST", "/auth/token", form={"grant_type": "authorization_code", "code": res["result"], "client_id": cid})
token = tokens["access_token"]
with s.connection.WebSocket(s.BASE, token) as ws:
    ws.command({"type": "config/core/update", "location_name": "Haus am See"})
    kid = ws.command({"type": "config/auth/create", "name": "Kid", "group_ids": ["system-users"]})
    ws.command({"type": "config/auth_provider/homeassistant/create", "user_id": kid["user"]["id"], "username": s.KID[0], "password": s.KID[1]})
    form = ws.command({"type": "auth/setup_mfa", "mfa_module_id": "totp"})
    secret = form["description_placeholders"]["code"]
    done = ws.command({"type": "auth/setup_mfa", "flow_id": form["flow_id"], "user_input": {"code": s.totp(secret)}})
    print("totp setup", done["type"])
(HERE / "state.json").write_text(json.dumps({"onboarding_access_token": token, "onboarding_refresh_token": tokens["refresh_token"], "onboarding_client_id": cid, "totp_secret": secret}))

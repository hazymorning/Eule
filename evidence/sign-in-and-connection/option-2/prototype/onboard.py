"""Onboard the throwaway probe instance with one owner account (the same calls the lab uses)."""

from hass import BASE, PASSWORD, USERNAME, WebSocket, request

CLIENT_ID = f"{BASE}/"

status, body = request("POST", "/api/onboarding/users", body={
    "client_id": CLIENT_ID, "name": "Owner", "username": USERNAME, "password": PASSWORD, "language": "en"})
assert status == 200, (status, body)
status, tokens = request("POST", "/auth/token", form={
    "grant_type": "authorization_code", "code": body["auth_code"], "client_id": CLIENT_ID})
assert status == 200, (status, tokens)
access = tokens["access_token"]
for path, payload in (("/api/onboarding/core_config", {}), ("/api/onboarding/analytics", {}),
                      ("/api/onboarding/integration", {"client_id": CLIENT_ID, "redirect_uri": CLIENT_ID})):
    status, reply = request("POST", path, body=payload, token=access)
    print(path, status)
ws = WebSocket()
print(ws.receive())
ws.send({"type": "auth", "access_token": access})
print(ws.receive())
print("revoke onboarding sign-in:", request("POST", "/auth/revoke", form={"token": tokens["refresh_token"]})[0])

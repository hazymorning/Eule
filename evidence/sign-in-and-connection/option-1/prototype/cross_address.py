"""Log in through one address of the server, exchange the code through the other."""
import sys
sys.argv = [sys.argv[0], sys.argv[1], sys.argv[2]]
import importlib.util
spec = importlib.util.spec_from_file_location("flow_helpers", "/proto/flow.py")
src = open("/proto/flow.py").read().split("async def main():")[0]
ns = {}
exec(compile(src, "/proto/flow.py", "exec"), ns)
BASE, ALT = sys.argv[1], sys.argv[2]
cid = "http://127.0.0.1:40111/"
verifier, challenge = ns["pkce"]()
status, step = ns["browser_login"](ALT, cid, cid, "s", challenge)
print("login through", ALT, status, step.get("type"))
status, _, raw = ns["http"]("POST", f"{BASE}/auth/token", form={"grant_type": "authorization_code", "code": step["result"], "client_id": cid, "code_verifier": verifier})
tokens = ns["js"](raw)
print("code exchanged through", BASE, status, sorted(tokens) if status == 200 else tokens)
print("revoke", ns["http"]("POST", f"{BASE}/auth/revoke", form={"token": tokens["refresh_token"]})[0])

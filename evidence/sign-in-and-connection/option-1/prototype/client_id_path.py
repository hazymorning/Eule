"""Loopback client_id with a path naming the app: accepted, and how it is listed."""
import asyncio, sys
src = open("/proto/flow.py").read().split("async def main():")[0]
ns = {"__name__": "helpers"}
exec(compile(src, "/proto/flow.py", "exec"), ns)
BASE = sys.argv[1]

async def main():
    listener = ns["LoopbackRedirect"]()
    cid = listener.uri + "zuhause"
    verifier, challenge = ns["pkce"]()
    status, step = ns["browser_login"](BASE, cid, cid, "st", challenge)
    print("login with client_id", cid, "->", status, step.get("type"))
    status, _, raw = ns["http"]("POST", f"{BASE}/auth/token", form={"grant_type": "authorization_code", "code": step["result"], "client_id": cid, "code_verifier": verifier})
    tokens = ns["js"](raw)
    session, ws, _, ok = await ns["ws_auth"](BASE, tokens["access_token"])
    listing = await ns["ws_call"](ws, 2, {"type": "auth/refresh_tokens"})
    print("listed as", [ (r["client_id"], r["client_name"]) for r in listing["result"] if r["client_id"] == cid])
    print("revoke", ns["http"]("POST", f"{BASE}/auth/revoke", form={"token": tokens["refresh_token"]})[0])
    await ws.close(); await session.close()
    listener.sock.close()

asyncio.run(main())

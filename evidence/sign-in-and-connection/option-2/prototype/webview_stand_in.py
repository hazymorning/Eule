"""Stand-in for the sign-in web view: real Chromium (the engine of Android System WebView), driven over
the DevTools protocol, phone viewport and a WebView user agent.

Two hooks play the two WebViewClient callbacks the option uses:
  * every request is paused; one whose origin is not the server's is refused (shouldInterceptRequest),
  * the navigation to the redirect URI is cancelled and its code and state are taken (shouldOverrideUrlLoading
    returning true).
The script then does what the app does next: exchange the code with the PKCE verifier, open the WebSocket,
and finally revoke (sign-out).

Usage: webview_stand_in.py <out_dir> <variant> [lang] [dark]
  variant: app (client id = origin + package path), bare (client id = origin, the frontend's own),
           loopback (client id on 127.0.0.1, the fallback for non-local IP literals)
"""

from __future__ import annotations

import asyncio
import base64
import hashlib
import json
import secrets
import subprocess
import sys
import time
import urllib.parse
import urllib.request
from pathlib import Path

import websockets

sys.path.insert(0, str(Path(__file__).resolve().parent))
from hass import PASSWORD, USERNAME, WebSocket, request  # noqa: E402

ORIGIN = "http://127.0.0.1:8133"
APP = "io.github.hazymorning.zuhause"
DEBUG_PORT = 9333
USER_AGENT = ("Mozilla/5.0 (Linux; Android 17; Pixel 9; wv) AppleWebKit/537.36 (KHTML, like Gecko) "
              "Version/4.0 Chrome/158.0.8127.36 Mobile Safari/537.36")

out_dir = Path(sys.argv[1])
variant = sys.argv[2]
lang = sys.argv[3] if len(sys.argv) > 3 else "en-GB"
dark = len(sys.argv) > 4 and sys.argv[4] == "dark"
out_dir.mkdir(parents=True, exist_ok=True)
tag = f"{variant}-{lang}{'-dark' if dark else ''}"

client_id = {"app": f"{ORIGIN}/{APP}", "bare": f"{ORIGIN}/", "loopback": f"http://127.0.0.1/{APP}"}[variant]
redirect_uri = client_id
state = secrets.token_urlsafe(24)
verifier = secrets.token_urlsafe(48)[:64]
challenge = base64.urlsafe_b64encode(hashlib.sha256(verifier.encode()).digest()).decode().rstrip("=")
authorize = ORIGIN + "/auth/authorize?" + urllib.parse.urlencode({
    "response_type": "code", "client_id": client_id, "redirect_uri": redirect_uri, "state": state,
    "code_challenge": challenge, "code_challenge_method": "S256"})

FIND_INPUTS = """
(() => {
  const found = [];
  const walk = (root) => {
    for (const el of root.querySelectorAll('*')) {
      if (el.tagName === 'INPUT' && el.type !== 'checkbox') found.push(el);
      if (el.shadowRoot) walk(el.shadowRoot);
    }
  };
  walk(document);
  window.__inputs = found;
  return found.map(e => e.type + ':' + (e.autocomplete || e.name || ''));
})()
"""

DESCRIBE = """
(() => {
  const texts = [];
  const walk = (root) => {
    for (const el of root.querySelectorAll('ha-alert, ha-checkbox, h1, a.forgot-password, ha-button')) {
      texts.push(el.tagName.toLowerCase() + ': ' + el.textContent.replace(/\\s+/g, ' ').trim().slice(0, 120));
    }
    for (const el of root.querySelectorAll('*')) if (el.shadowRoot) walk(el.shadowRoot);
  };
  walk(document);
  return texts;
})()
"""


class Cdp:
    def __init__(self, ws) -> None:
        self.ws, self.next_id, self.pending, self.events = ws, 1, {}, asyncio.Queue()

    async def pump(self) -> None:
        async for raw in self.ws:
            message = json.loads(raw)
            if "id" in message and message["id"] in self.pending:
                self.pending.pop(message["id"]).set_result(message)
            elif "method" in message:
                await self.events.put(message)

    async def call(self, method: str, **params) -> dict:
        future = asyncio.get_running_loop().create_future()
        self.pending[self.next_id] = future
        await self.ws.send(json.dumps({"id": self.next_id, "method": method, "params": params}))
        self.next_id += 1
        reply = await future
        if "error" in reply:
            raise RuntimeError(f"{method}: {reply['error']}")
        return reply.get("result", {})


async def main() -> None:
    profile = Path(f"/tmp/zuhause/sign-in-option-2/chrome-profile-{tag}")
    chrome = subprocess.Popen([
        "google-chrome", "--headless=new", "--no-sandbox", "--disable-gpu", f"--remote-debugging-port={DEBUG_PORT}",
        f"--user-data-dir={profile}", "--no-first-run", "--no-proxy-server", "--disable-background-networking",
        "--disable-component-update", "--disable-sync", "about:blank"],
        stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    log: list[str] = []
    try:
        for _ in range(50):
            try:
                pages = json.load(urllib.request.urlopen(f"http://127.0.0.1:{DEBUG_PORT}/json/list", timeout=1))
                page = next(p for p in pages if p["type"] == "page")
                break
            except (OSError, StopIteration):
                await asyncio.sleep(0.2)
        async with websockets.connect(page["webSocketDebuggerUrl"], max_size=64 * 1024 * 1024) as ws:
            cdp = Cdp(ws)
            pump = asyncio.create_task(cdp.pump())
            await cdp.call("Page.enable")
            await cdp.call("Network.enable")
            await cdp.call("Emulation.setDeviceMetricsOverride", width=412, height=915, deviceScaleFactor=2, mobile=True)
            await cdp.call("Emulation.setUserAgentOverride", userAgent=USER_AGENT, acceptLanguage=lang)
            await cdp.call("Emulation.setLocaleOverride", locale=lang)
            await cdp.call("Emulation.setEmulatedMedia", features=[
                {"name": "prefers-color-scheme", "value": "dark" if dark else "light"}])
            await cdp.call("Fetch.enable", patterns=[{"urlPattern": "*", "requestStage": "Request"}])

            captured: dict = {}
            origins: dict[str, int] = {}

            async def handle_events() -> None:
                while True:
                    event = await cdp.events.get()
                    method, params = event["method"], event["params"]
                    if method == "Network.requestWillBeSent" and params["request"]["url"].startswith(redirect_uri):
                        captured["initiator"] = params.get("initiator", {}).get("type")
                        captured["type"] = params.get("type")
                    if method != "Fetch.requestPaused":
                        continue
                    url = params["request"]["url"]
                    parts = urllib.parse.urlsplit(url)
                    origin = f"{parts.scheme}://{parts.netloc}"
                    if url.startswith(redirect_uri + "?") and params["resourceType"] == "Document":
                        query = urllib.parse.parse_qs(parts.query)
                        captured.update(code=query.get("code", [None])[0], state=query.get("state", [None])[0],
                                        method=params["request"]["method"], resourceType=params["resourceType"],
                                        keys=sorted(query))
                        await cdp.call("Fetch.failRequest", requestId=params["requestId"], errorReason="Aborted")
                        log.append(f"cancelled navigation to redirect URI (method {params['request']['method']}, "
                                   f"query keys {sorted(query)})")
                    elif origin != ORIGIN:
                        origins[origin] = origins.get(origin, 0) + 1
                        await cdp.call("Fetch.failRequest", requestId=params["requestId"], errorReason="BlockedByClient")
                        log.append(f"refused off-origin request: {url[:100]}")
                    else:
                        origins[origin] = origins.get(origin, 0) + 1
                        await cdp.call("Fetch.continueRequest", requestId=params["requestId"])

            events = asyncio.create_task(handle_events())
            started = time.monotonic()
            await cdp.call("Page.navigate", url=authorize)
            inputs = []
            for _ in range(100):
                await asyncio.sleep(0.2)
                inputs = (await cdp.call("Runtime.evaluate", expression=FIND_INPUTS, returnByValue=True))["result"]["value"]
                if len(inputs) >= 2:
                    break
            await asyncio.sleep(1.0)
            log.append(f"form ready after {time.monotonic() - started:.1f}s, inputs: {inputs}")
            log.append("page shows: " + json.dumps((await cdp.call(
                "Runtime.evaluate", expression=DESCRIBE, returnByValue=True))["result"]["value"], ensure_ascii=False))
            shot = await cdp.call("Page.captureScreenshot", format="png")
            (out_dir / f"authorize-{tag}.png").write_bytes(base64.b64decode(shot["data"]))

            for index, text in ((0, USERNAME), (1, PASSWORD)):
                await cdp.call("Runtime.evaluate", expression=f"window.__inputs[{index}].focus()")
                await cdp.call("Input.insertText", text=text)
            await cdp.call("Input.dispatchKeyEvent", type="keyDown", key="Enter", code="Enter",
                           windowsVirtualKeyCode=13, text="\r")
            await cdp.call("Input.dispatchKeyEvent", type="keyUp", key="Enter", code="Enter", windowsVirtualKeyCode=13)
            for _ in range(100):
                if "code" in captured and "initiator" in captured:
                    break
                await asyncio.sleep(0.1)
            log.append(f"redirect seen: initiator={captured.get('initiator')}, type={captured.get('type')}, "
                       f"state matches={captured.get('state') == state}")
            log.append(f"requests by origin: {origins}")
            events.cancel()
            pump.cancel()
    finally:
        chrome.terminate()
        chrome.wait()
        subprocess.run(["rm", "-rf", str(profile)])

    if not captured.get("code"):
        log.append("NO CODE CAPTURED")
        print("\n".join(log))
        sys.exit(1)
    status, tokens = request("POST", "/auth/token", form={
        "grant_type": "authorization_code", "code": captured["code"], "client_id": client_id,
        "code_verifier": verifier})
    log.append(f"code exchange with PKCE verifier: {status}, keys {sorted(tokens) if isinstance(tokens, dict) else tokens}")
    socket = WebSocket()
    socket.receive()
    socket.send({"type": "auth", "access_token": tokens["access_token"]})
    log.append(f"WebSocket: {socket.receive()}")
    socket.close()
    log.append(f"sign-out, POST /auth/revoke: {request('POST', '/auth/revoke', form={'token': tokens['refresh_token']})[0]}")
    print(f"[{tag}] client_id={client_id}")
    print("\n".join("  " + line for line in log))


asyncio.run(main())

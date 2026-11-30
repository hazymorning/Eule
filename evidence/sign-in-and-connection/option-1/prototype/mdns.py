"""Browse _home-assistant._tcp.local. and print what an app learns without signing in."""

import asyncio
import sys
import time

from zeroconf import ServiceStateChange
from zeroconf.asyncio import AsyncServiceBrowser, AsyncServiceInfo, AsyncZeroconf

TYPE = "_home-assistant._tcp.local."


async def main(seconds):
    azc = AsyncZeroconf()
    found = []

    def on_change(zeroconf, service_type, name, state_change):
        if state_change is ServiceStateChange.Added:
            found.append((time.monotonic(), name))

    t0 = time.monotonic()
    browser = AsyncServiceBrowser(azc.zeroconf, [TYPE], handlers=[on_change])
    await asyncio.sleep(seconds)
    for at, name in found:
        info = AsyncServiceInfo(TYPE, name)
        await info.async_request(azc.zeroconf, 3000)
        props = {k.decode(): (v or b"").decode() for k, v in (info.properties or {}).items()}
        print(f"found after {round((at - t0) * 1000)} ms: {name}")
        print("  server", info.server, "addresses", info.parsed_addresses(), "port", info.port)
        print("  txt", props)
    if not found:
        print("nothing found in", seconds, "s")
    await browser.async_cancel()
    await azc.async_close()


asyncio.run(main(float(sys.argv[1]) if len(sys.argv) > 1 else 4))

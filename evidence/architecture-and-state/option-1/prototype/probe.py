"""Observe how call_service results and subscribe_entities changes interleave, and what errors look like."""

import json
import sys
import time

from wsclient import Client

HOST, PORT, TOKENS = sys.argv[1], int(sys.argv[2]), sys.argv[3]
token = json.load(open(TOKENS))["access_token"]

c = Client(HOST, PORT)
print("auth:", c.auth(token)["type"])
mid, _ = c.send({"type": "supported_features", "features": {"coalesce_messages": 1}})
c.wait_result(mid)

for kind in ("config/area_registry/list", "config/floor_registry/list",
             "config/device_registry/list", "config/entity_registry/list_for_display", "get_config"):
    mid, ts = c.send({"type": kind})
    t, m, _ = c.wait_result(mid)
    result = m["result"]
    count = len(result) if isinstance(result, list) else len(result.get("entities", result))
    print(f"{kind}: {count} entries, {len(json.dumps(result))} bytes, {1000 * (t - ts):.1f} ms")

states = {}
sub, ts = c.send({"type": "subscribe_entities"})
t, m, _ = c.wait_result(sub)
t_init, init = c.take(10)
assert init["type"] == "event" and "a" in init["event"], init
states.update(init["event"]["a"])
print(f"subscribe_entities: result {1000 * (t - ts):.1f} ms, initial event {1000 * (t_init - ts):.1f} ms, "
      f"{len(init['event']['a'])} entities, {len(json.dumps(init))} bytes")


def context_text(ctx):
    return json.dumps(ctx, separators=(",", ":"))


def run(name, domain, service, entity_id, data=None, watch=None, window=7.0):
    watch = set(watch or [entity_id])
    while c.take(0.05):
        pass
    msg = {"type": "call_service", "domain": domain, "service": service, "target": {"entity_id": entity_id}}
    if data:
        msg["service_data"] = data
    mid, ts = c.send(msg)
    print(f"\n== {name}: {domain}.{service} {entity_id} {data or ''}")
    end = ts + window
    while (left := end - time.monotonic()) > 0:
        item = c.take(left)
        if item is None:
            break
        t, m = item
        dt = 1000 * (t - ts)
        if m.get("type") == "result" and m.get("id") == mid:
            if m["success"]:
                print(f"  {dt:8.1f} ms  result success context={context_text(m['result']['context'])}")
            else:
                print(f"  {dt:8.1f} ms  result ERROR {context_text(m['error'])}")
        elif m.get("type") == "event" and m.get("id") == sub:
            for eid, diff in m["event"].get("c", {}).items():
                if eid in watch:
                    plus = diff.get("+", {})
                    print(f"  {dt:8.1f} ms  change {eid} state={plus.get('s', '-')} "
                          f"attrs={sorted(plus.get('a', {}).keys())[:4]} context={context_text(plus.get('c'))}")
            for eid in m["event"].get("a", {}):
                if eid in watch:
                    print(f"  {dt:8.1f} ms  add {eid}")
        elif m.get("type") == "_closed":
            print("  closed", m)
            return


ids = sorted(states)
print("lights:", [i for i in ids if i.startswith("light.")])
print("locks:", [i for i in ids if i.startswith("lock.")], "covers:", [i for i in ids if i.startswith("cover.")][:4])
print("bed_light now:", states.get("light.bed_light", {}).get("s"))

run("demo light on", "light", "turn_on", "light.bed_light")
run("demo light on again (no change)", "light", "turn_on", "light.bed_light", window=6.5)
run("demo light brightness", "light", "turn_on", "light.bed_light", {"brightness_pct": 40}, window=2)
run("demo light off", "light", "turn_off", "light.bed_light", window=2)
run("group of two", "light", "turn_on", "light.pair",
    watch=["light.pair", "light.bed_light", "light.ceiling_lights"], window=3)
run("slow lamp (state follows 2 s later via automation)", "light", "turn_on", "light.slow_lamp",
    watch=["light.slow_lamp", "input_boolean.slow_request", "input_boolean.slow_lamp"], window=5)
run("unavailable lamp", "light", "turn_on", "light.gone_lamp", window=6)
run("missing entity", "light", "turn_on", "light.nope", window=2)
run("invalid brightness", "light", "turn_on", "light.bed_light", {"brightness": 999}, window=2)
run("unknown service", "light", "explode", "light.bed_light", window=2)
locks = [i for i in ids if i.startswith("lock.")]
for lock in locks:
    run(f"lock {lock}", "lock", "lock" if states[lock]["s"] != "locked" else "unlock", lock, window=4)
covers = [i for i in ids if i.startswith("cover.")]
if covers:
    run(f"cover {covers[0]}", "cover", "open_cover" if states[covers[0]]["s"] != "open" else "close_cover",
        covers[0], window=8)
mid, ts = c.send({"type": "ping"})
t, m = c.take(5)
print(f"\nping: {1000 * (t - ts):.1f} ms ({m['type']})")
print("bytes received:", c.bytes_in)

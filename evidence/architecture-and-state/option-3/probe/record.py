"""Record the grown instance's registries, initial states and 20 s of live state messages."""
import json, sys, time
sys.path.insert(0, "/tmp/zuhause/architecture-and-state-3/probe")
from connection import WebSocket
out = "/tmp/zuhause/architecture-and-state-3/proto/data"
tok = open("/tmp/zuhause/ha/grown.token").read().strip()
with WebSocket("127.0.0.1", 8124, tok) as ws:
    for command, name in (("config/area_registry/list", "areas"), ("config/device_registry/list", "devices"),
                          ("config/entity_registry/list_for_display", "entities")):
        json.dump(ws.command({"type": command}), open(f"{out}/{name}.json", "w"))
    sub = ws.subscribe({"type": "subscribe_entities"})
    events, started, first = [], time.monotonic(), None
    while time.monotonic() - started < 20:
        try:
            m = ws.receive(0.5)
        except TimeoutError:
            continue
        if m.get("id") == sub and m.get("type") == "event":
            if first is None:
                first = m["event"]
                continue
            events.append({"at_ms": round((time.monotonic() - started) * 1000, 1), "event": m["event"]})
    json.dump(first, open(f"{out}/initial.json", "w"))
    json.dump(events, open(f"{out}/churn.json", "w"))
    print("initial", len(first["a"]), "churn messages", len(events))

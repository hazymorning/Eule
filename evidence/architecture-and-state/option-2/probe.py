"""Order and timing of call_service results versus subscribe_entities events, on a private instance."""

import json
import sys
import time

sys.path.insert(0, "/tmp/zuhause/architecture-and-state-option-2")
from connection import WebSocket  # noqa: E402

token = json.load(open("/tmp/zuhause/architecture-and-state-option-2/token.json"))["access_token"]
ws = WebSocket("127.0.0.1", 8198, token)
print("ha_version", ws.ha_version)
next_id = 1


def send(message):
    global next_id
    message = {**message, "id": next_id}
    next_id += 1
    ws.send(message)
    return message["id"]


def log_until(start, stop_after_result_of, linger):
    """Print every message with its time since start; stop `linger` s after the awaited result."""
    deadline = None
    while True:
        remaining = (deadline - time.monotonic()) if deadline else 10
        if remaining <= 0:
            return
        try:
            message = ws.receive(remaining)
        except (TimeoutError, OSError):
            return
        t = (time.monotonic() - start) * 1000
        kind = message.get("type")
        if kind == "result":
            body = message.get("error") if not message["success"] else list((message.get("result") or {}).keys())
            print(f"  {t:7.1f} ms  result id={message['id']} success={message['success']} {body}")
            if message["id"] == stop_after_result_of:
                deadline = time.monotonic() + linger
        elif kind == "event":
            event = message["event"]
            summary = {k: (list(v.keys()) if isinstance(v, dict) else v) for k, v in event.items()}
            changes = event.get("c", {})
            detail = {e: d.get("+", {}).get("s") for e, d in changes.items()}
            print(f"  {t:7.1f} ms  event id={message['id']} {summary} states={detail}")
        else:
            print(f"  {t:7.1f} ms  {kind}")


send({"type": "supported_features", "features": {"coalesce_messages": 1}})
sub = send({"type": "subscribe_entities"})
start = time.monotonic()
first = None
while first is None:
    message = ws.receive(10)
    if message.get("type") == "event" and message["id"] == sub:
        first = message
print("subscribe_entities first event keys:", list(first["event"].keys()),
      "entities:", len(first["event"]["a"]), "bytes:", len(json.dumps(first)))
sample = first["event"]["a"].get("light.slow_lamp")
print("compressed state sample light.slow_lamp:", json.dumps(sample))
log_until(start, None, 0.5)

for title, call in [
    ("A input_boolean.toggle (integration writes state inside the call)",
     {"domain": "input_boolean", "service": "toggle", "target": {"entity_id": ["input_boolean.hall"]}}),
    ("B light.turn_on on a light whose turn_on waits 1.5 s before the state changes",
     {"domain": "light", "service": "turn_on", "target": {"entity_id": ["light.slow_lamp"]}}),
    ("B2 light.turn_on on a light that confirms 0.8 s after the call returned",
     {"domain": "light", "service": "turn_on", "target": {"entity_id": ["light.late_lamp"]}}),
    ("C light.turn_on on an entity that does not exist",
     {"domain": "light", "service": "turn_on", "target": {"entity_id": ["light.does_not_exist"]}}),
    ("D light.turn_on with invalid service_data",
     {"domain": "light", "service": "turn_on", "target": {"entity_id": ["light.slow_lamp"]},
      "service_data": {"brightness_pct": "very"}}),
    ("E service that does not exist",
     {"domain": "light", "service": "dance", "target": {"entity_id": ["light.slow_lamp"]}}),
]:
    print("==", title)
    start = time.monotonic()
    call_id = send({"type": "call_service", **call})
    log_until(start, call_id, 2.5)

print("== F registry update events")
for event_type in ["entity_registry_updated", "device_registry_updated", "area_registry_updated", "floor_registry_updated"]:
    send({"type": "subscribe_events", "event_type": event_type})
start = time.monotonic()
create = send({"type": "config/area_registry/create", "name": f"Probe room {int(time.time())}"})
log_until(start, create, 1.0)

print("== G sizes of the registry lists")
ws._next_id = next_id
for command in ["config/area_registry/list", "config/floor_registry/list", "config/device_registry/list",
                "config/entity_registry/list_for_display"]:
    result = ws.command({"type": command})
    print(f"  {command}: {len(json.dumps(result))} bytes")
ws.close()

print("== H reconnect: the first subscribe_entities event after a new connection is a full snapshot")
ws = WebSocket("127.0.0.1", 8198, token)
next_id = 1
sub = send({"type": "subscribe_entities"})
while True:
    message = ws.receive(10)
    if message.get("type") == "event" and message["id"] == sub:
        print("  first event keys:", list(message["event"].keys()), "entities:", len(message["event"]["a"]))
        break
ws.close()

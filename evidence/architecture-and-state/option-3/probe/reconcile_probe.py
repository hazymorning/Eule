"""Probe the facts option 3's reconciliation and last known state rely on.

Runs against the lab instances (tidy on 8123, grown on 8124). Touches one light on tidy and
restores it. Prints a log; nothing is written to Home Assistant beyond that light.
"""

import json
import sys
import time

sys.path.insert(0, "/tmp/zuhause/architecture-and-state-3/probe")
from connection import WebSocket  # noqa: E402


def token(name):
    return open(f"/tmp/zuhause/ha/{name}.token").read().strip()


class Session:
    def __init__(self, port, name):
        started = time.monotonic()
        self.ws = WebSocket("127.0.0.1", port, token(name))
        self.auth_s = time.monotonic() - started
        self.next_id = 1000
        self.ws.send({"id": self.take_id(), "type": "supported_features", "features": {"coalesce_messages": 1}})
        self.wait_result(self.next_id - 1)

    def take_id(self):
        self.next_id += 1
        return self.next_id - 1

    def receive(self, timeout):
        try:
            return self.ws.receive(timeout)
        except (TimeoutError, OSError):
            return None

    def wait_result(self, message_id, timeout=10):
        deadline = time.monotonic() + timeout
        while time.monotonic() < deadline:
            message = self.receive(max(deadline - time.monotonic(), 0.05))
            if message and message.get("id") == message_id and message.get("type") == "result":
                return message
        raise TimeoutError(message_id)

    def command(self, payload, timeout=30):
        message_id = self.take_id()
        raw = json.dumps({**payload, "id": message_id})
        self.ws.send({**payload, "id": message_id})
        reply = self.wait_result(message_id, timeout)
        return reply, len(raw)


def subscribe_entities(session):
    message_id = session.take_id()
    session.ws.send({"id": message_id, "type": "subscribe_entities"})
    result = session.wait_result(message_id)
    assert result["success"], result
    while True:
        message = session.receive(10)
        if message and message.get("id") == message_id and message.get("type") == "event":
            return message_id, message["event"]


def observe_call(session, subscription, entity_id, domain, service, data=None, target=None, wait=1.5):
    """Send call_service and log result and state events for entity_id, with times and order."""
    message_id = session.take_id()
    payload = {"id": message_id, "type": "call_service", "domain": domain, "service": service}
    if data:
        payload["service_data"] = data
    payload["target"] = target or {"entity_id": [entity_id]}
    sent = time.monotonic()
    session.ws.send(payload)
    log = []
    result = None
    deadline = sent + wait
    while time.monotonic() < deadline:
        message = session.receive(max(deadline - time.monotonic(), 0.02))
        if message is None:
            continue
        at = (time.monotonic() - sent) * 1000
        if message.get("id") == message_id and message.get("type") == "result":
            result = message
            log.append(("result", round(at, 1), message.get("success"), message.get("result") or message.get("error")))
        elif message.get("id") == subscription and message.get("type") == "event":
            event = message["event"]
            for kind in ("a", "c"):
                if entity_id in event.get(kind, {}):
                    log.append((f"state {kind}", round(at, 1), event[kind][entity_id]))
    return result, log


def print_call(title, result, log):
    print(f"\n-- {title}")
    for line in log:
        print("  ", line)
    if result is None:
        print("   no result within the window")


def main():
    print("== tidy (8123)")
    tidy = Session(8123, "tidy")
    print("auth round trip s:", round(tidy.auth_s, 3))
    subscription, initial = subscribe_entities(tidy)
    lamp = "light.desk_lamp"
    before = initial["a"][lamp]
    print("initial subscribe_entities keys:", sorted(initial.keys()), "entities:", len(initial["a"]))
    print("compressed state of", lamp, json.dumps(before)[:300])

    result, log = observe_call(tidy, subscription, lamp, "light", "turn_off")
    print_call("turn_off (state change expected)", result, log)
    context = result["result"]["context"]["id"] if result and result.get("success") else None
    changes = [entry for entry in log if entry[0].startswith("state")]
    if changes and context:
        diff = changes[0][2]
        carried = diff.get("+", {}).get("c")
        carried_id = carried if isinstance(carried, str) else (carried or {}).get("id")
        print("   context id in result == context id in state diff:", carried_id == context)

    result, log = observe_call(tidy, subscription, lamp, "light", "turn_on", {"brightness_pct": 40})
    print_call("turn_on brightness_pct 40 (state change expected)", result, log)

    result, log = observe_call(tidy, subscription, lamp, "light", "turn_on", {"brightness_pct": 40})
    print_call("turn_on brightness_pct 40 again (no-op)", result, log)

    result, log = observe_call(tidy, subscription, lamp, "light", "turn_on", {"brightness_pct": 150})
    print_call("turn_on brightness_pct 150 (invalid data)", result, log)

    result, log = observe_call(tidy, subscription, "light.does_not_exist", "light", "turn_on")
    print_call("turn_on on a missing entity", result, log)

    result, log = observe_call(tidy, subscription, lamp, "light", "turn_on",
                               target={"entity_id": [lamp, "light.does_not_exist"]})
    print_call("turn_on on an existing plus a missing entity", result, log)

    if before["s"] == "on":
        restore = observe_call(tidy, subscription, lamp, "light", "turn_on",
                               {"brightness": before["a"].get("brightness") or 255})
    else:
        restore = observe_call(tidy, subscription, lamp, "light", "turn_off")
    print_call(f"restore to {before['s']}", *restore)

    print("\n== grown (8124)")
    started = time.monotonic()
    grown = Session(8124, "grown")
    sizes = {}
    for command in ("config/area_registry/list", "config/floor_registry/list",
                    "config/device_registry/list", "config/entity_registry/list_for_display"):
        reply, _ = grown.command({"type": command})
        sizes[command] = len(json.dumps(reply["result"]))
    subscription, initial = subscribe_entities(grown)
    synced = time.monotonic() - started
    sizes["subscribe_entities initial"] = len(json.dumps(initial))
    print("full sync (connect, auth, 4 registries, initial states) s:", round(synced, 3))
    for key, value in sizes.items():
        print(f"   {key}: {value} bytes")

    unavailable = [entity for entity, state in initial["a"].items()
                   if state["s"] == "unavailable" and entity.split(".")[0] in ("light", "switch")]
    print("unavailable lights and switches:", unavailable[:5])
    if unavailable:
        target = unavailable[0]
        domain = target.split(".")[0]
        result, log = observe_call(grown, subscription, target, domain, "turn_on", wait=2.0)
        print_call(f"turn_on on unavailable {target}", result, log)

    for name, session, sub in (("tidy", tidy, None), ("grown", grown, subscription)):
        if sub is None:
            sub, _ = subscribe_entities(session)
        counted, entities, started = 0, set(), time.monotonic()
        while time.monotonic() - started < 15:
            message = session.receive(0.5)
            if message and message.get("id") == sub and message.get("type") == "event":
                for kind in ("a", "c", "r"):
                    part = message["event"].get(kind) or {}
                    counted += len(part)
                    entities.update(part if isinstance(part, dict) else part)
        print(f"idle churn {name}: {counted} state messages for {len(entities)} entities in 15 s")


if __name__ == "__main__":
    main()

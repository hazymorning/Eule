"""Verification of a running instance: counts, areas, commands, forecasts, images."""

from __future__ import annotations

import collections
import time
from typing import Any, Callable

from connection import HomeAssistantError, Rest, WebSocket
from instance import Instance, log


def _toggle(domain: str) -> Callable[[dict], tuple[str, dict]]:
    return lambda state: (f"{domain}.turn_off" if state["state"] == "on" else f"{domain}.turn_on", {})


def _climate(state: dict) -> tuple[str, dict]:
    attributes = state["attributes"]
    target = attributes["temperature"] + attributes.get("target_temp_step", 0.5)
    if target > attributes["max_temp"]:
        target = attributes["temperature"] - 1
    return "climate.set_temperature", {"temperature": target}


def _media(state: dict) -> tuple[str, dict]:
    return {
        "playing": ("media_player.media_pause", {}),
        "off": ("media_player.turn_on", {}),
    }.get(state["state"], ("media_player.media_play", {}))


def _select_in(domain: str) -> Callable[[dict], tuple[str, dict]]:
    def action(state: dict) -> tuple[str, dict]:
        options = state["attributes"]["options"]
        following = options[(options.index(state["state"]) + 1) % len(options)]
        return f"{domain}.select_option", {"option": following}
    return action


def _number_in(domain: str) -> Callable[[dict], tuple[str, dict]]:
    def action(state: dict) -> tuple[str, dict]:
        attributes = state["attributes"]
        value = float(state["state"]) + attributes["step"]
        if value > attributes["max"]:
            value = attributes["min"]
        return f"{domain}.set_value", {"value": value}
    return action


def _attribute(name: str) -> Callable[[dict, dict], bool]:
    return lambda before, after: before["attributes"].get(name) != after["attributes"].get(name)


def _state_changed(before: dict, after: dict) -> bool:
    return before["state"] != after["state"]


def _settled(*final: str) -> Callable[[dict, dict], bool]:
    return lambda before, after: after["state"] in final and after["state"] != before["state"]


# domain: (action for the current state, change test, seconds to wait, restore afterwards)
COMMANDS: dict[str, tuple[Callable, Callable, float, bool]] = {
    "light": (_toggle("light"), _state_changed, 5, True),
    "switch": (_toggle("switch"), _state_changed, 5, True),
    "fan": (_toggle("fan"), _state_changed, 5, True),
    "input_boolean": (_toggle("input_boolean"), _state_changed, 5, True),
    "automation": (_toggle("automation"), _state_changed, 5, True),
    "climate": (_climate, _attribute("temperature"), 5, True),
    "cover": (lambda s: ("cover.close_cover" if s["state"] == "open" else "cover.open_cover", {}),
              _settled("open", "closed"), 40, True),
    "valve": (lambda s: ("valve.close_valve" if s["state"] == "open" else "valve.open_valve", {}),
              _settled("open", "closed"), 10, True),
    "lock": (lambda s: ("lock.unlock" if s["state"] == "locked" else "lock.lock", {}),
             _settled("locked", "unlocked"), 10, True),
    "media_player": (_media, _state_changed, 5, True),
    "vacuum": (lambda s: ("vacuum.start" if s["state"] in ("docked", "idle") else "vacuum.return_to_base", {}),
               _state_changed, 10, True),
    "scene": (lambda s: ("scene.turn_on", {}), _state_changed, 5, False),
    "script": (lambda s: ("script.turn_off" if s["state"] == "on" else "script.turn_on", {}),
               lambda before, after: _state_changed(before, after) or _attribute("last_triggered")(before, after),
               5, False),
    "button": (lambda s: ("button.press", {}), _state_changed, 5, False),
    "select": (_select_in("select"), _state_changed, 5, True),
    "number": (_number_in("number"), _state_changed, 5, True),
    "input_select": (_select_in("input_select"), _state_changed, 5, True),
    "input_number": (_number_in("input_number"), _state_changed, 5, True),
    "counter": (lambda s: ("counter.decrement" if int(s["state"]) % 2 else "counter.increment", {}),
                _state_changed, 5, True),
    "timer": (lambda s: ("timer.cancel" if s["state"] == "active" else "timer.start", {}), _state_changed, 5, True),
    "input_text": (lambda s: ("input_text.set_value", {"value": "" if s["state"] == "check" else "check"}),
                   _state_changed, 5, True),
    "input_datetime": (lambda s: ("input_datetime.set_datetime",
                                  {"time": "06:30:00" if s["state"] == "07:00:00" else "07:00:00"}),
                       _state_changed, 5, False),
}


# Domains whose state is the time of the last use, unknown until first used.
STATELESS = ("scene", "button")


class Verification:
    def __init__(self, instance: Instance, rest: Rest, socket: WebSocket) -> None:
        self.instance = instance
        self.rest = rest
        self.socket = socket
        self.results: list[dict[str, Any]] = []

    def record(self, name: str, ok: bool, detail: str, quiet: bool = False) -> bool:
        self.results.append({"check": name, "ok": ok, "detail": detail})
        if not quiet or not ok:
            log(f"  {'ok  ' if ok else 'FAIL'} {name:<26} {detail}")
        return ok

    def state(self, entity_id: str) -> dict | None:
        try:
            return self.rest.get(f"/api/states/{entity_id}")
        except HomeAssistantError:
            return None

    def call(self, service: str, entity_id: str | None, data: dict) -> None:
        domain, name = service.split(".", 1)
        message = {"type": "call_service", "domain": domain, "service": name, "service_data": data}
        if entity_id:
            message["target"] = {"entity_id": entity_id}
        self.socket.command(message)

    def wait_for(self, entity_id: str, before: dict, changed: Callable, timeout: float) -> tuple[dict | None, float]:
        started = time.monotonic()
        while time.monotonic() - started < timeout:
            after = self.state(entity_id)
            if changed(before, after):
                return after or {}, time.monotonic() - started
            time.sleep(0.1)
        return None, timeout

    def command(self, label: str, entity_id: str, quiet: bool = False) -> bool:
        domain = entity_id.split(".", 1)[0]
        action, changed, timeout, restore = COMMANDS[domain]
        before = self.state(entity_id)
        service, data = action(before)
        self.call(service, entity_id, data)
        after, elapsed = self.wait_for(entity_id, before, changed, timeout)
        if after is None:
            return self.record(label, False, f"{entity_id}: {service} left it {self.state(entity_id)['state']}", quiet)
        detail = f"{entity_id}: {service} {before['state']} -> {after['state']} in {elapsed:.1f}s"
        if domain == "climate":
            detail += f" (target {before['attributes']['temperature']} -> {after['attributes']['temperature']})"
        if restore:
            service, data = action(after)
            self.call(service, entity_id, data)
            restored, _ = self.wait_for(entity_id, after, changed, timeout)
            detail += ", restored" if restored else ", NOT restored"
        return self.record(label, True, detail, quiet)

    def batch(self, entity_ids: list[str]) -> dict[str, bool]:
        """Command all entities at once, wait until each changed, then restore them the same way."""
        results = {}
        pending = {}
        for entity_id in entity_ids:
            action = COMMANDS[entity_id.split(".", 1)[0]][0]
            before = self.state(entity_id)
            service, data = action(before)
            self.call(service, entity_id, data)
            pending[entity_id] = before
        changed_states = self._settle(pending)
        restore = {}
        for entity_id, before in pending.items():
            after = changed_states.get(entity_id)
            action, _, _, restorable = COMMANDS[entity_id.split(".", 1)[0]]
            results[entity_id] = self.record(
                f"every {entity_id.split('.', 1)[0]}", after is not None,
                f"{entity_id}: {before['state']} -> {after['state'] if after else 'unchanged'}", quiet=True)
            if after is not None and restorable:
                service, data = action(after)
                self.call(service, entity_id, data)
                restore[entity_id] = after
        for entity_id in set(restore) - set(self._settle(restore)):
            self.record("restore", False, f"{entity_id} was not restored")
        return results

    def _settle(self, pending: dict[str, dict]) -> dict[str, dict]:
        """Wait until each entity changed from the given state; return those that did."""
        done: dict[str, dict] = {}
        deadline = time.monotonic() + max((COMMANDS[e.split(".", 1)[0]][2] for e in pending), default=0)
        while len(done) < len(pending) and time.monotonic() < deadline:
            states = {state["entity_id"]: state for state in self.socket.command({"type": "get_states"})}
            for entity_id, before in pending.items():
                changed = COMMANDS[entity_id.split(".", 1)[0]][1]
                if entity_id not in done and changed(before, states[entity_id]):
                    done[entity_id] = states[entity_id]
            time.sleep(0.25)
        return done


def _pick(states: dict[str, dict], entries: dict[str, dict], domain: str, platform: str | None = None) -> str | None:
    candidates = [
        entity_id for entity_id, state in states.items()
        if entity_id.startswith(f"{domain}.") and state["state"] != "unavailable"
        and (state["state"] != "unknown" or domain in STATELESS)
        and entity_id in entries and entries[entity_id]["hidden_by"] is None
        and (platform is None or entries[entity_id]["platform"] == platform)
    ]
    if domain == "cover":
        candidates.sort(key=lambda entity_id: states[entity_id]["attributes"].get("current_position", 0) != 0)
    return candidates[0] if candidates else None


# Domains whose use changes other entities; commanded one at a time after the rest.
SIDE_EFFECTS = ("automation", "button", "scene", "script")


def _every(run: Verification, states: dict[str, dict], entries: dict[str, dict]) -> None:
    """Command every controllable entity and restore it.

    Entities a group or switch_as_x stands for are left to their stand-in, whose own check covers them.
    """
    def eligible(entity_id: str) -> bool:
        domain = entity_id.split(".", 1)[0]
        entry = entries.get(entity_id, {})
        state = states[entity_id]["state"]
        return (domain in COMMANDS and state != "unavailable" and (state != "unknown" or domain in STATELESS)
                and entry.get("platform") != "group" and entry.get("hidden_by") != "integration")

    targets = sorted(entity_id for entity_id in states if eligible(entity_id))
    batch = [entity_id for entity_id in targets if entity_id.split(".", 1)[0] not in SIDE_EFFECTS]
    results = run.batch(batch)
    for entity_id in targets:
        if entity_id not in batch:
            results[entity_id] = run.command(entity_id.split(".", 1)[0], entity_id, quiet=True)
    per_domain: dict[str, list[int]] = collections.defaultdict(lambda: [0, 0])
    for entity_id, ok in results.items():
        per_domain[entity_id.split(".", 1)[0]][0 if ok else 1] += 1
    for domain, (passed, failed) in sorted(per_domain.items()):
        run.record(f"every {domain}", not failed, f"{passed} of {passed + failed} entities changed state")


def verify(instance: Instance, every: bool = False) -> dict[str, Any]:
    rest = instance.rest()
    log(f"== {instance.name} ({instance.url})")
    with instance.socket() as socket:
        run = Verification(instance, rest, socket)
        states = {state["entity_id"]: state for state in socket.command({"type": "get_states"})}
        entries = {entry["entity_id"]: entry for entry in socket.command({"type": "config/entity_registry/list"})}
        devices = {device["id"]: device for device in socket.command({"type": "config/device_registry/list"})}
        areas = socket.command({"type": "config/area_registry/list"})
        floors = {floor["floor_id"]: floor for floor in socket.command({"type": "config/floor_registry/list"})}

        counts = _counts(states, entries, devices, areas, floors)
        log("  states per domain: " + ", ".join(f"{d} {n}" for d, n in sorted(counts["states_per_domain"].items())))
        log("  registry: " + ", ".join(f"{k} {v}" for k, v in counts["registry"].items()))
        for area in counts["areas"]:
            log(f"  area {area['name']!r} (floor {area['floor']}): {area['devices']} devices, "
                + ", ".join(f"{d} {n}" for d, n in sorted(area["entities"].items())))

        for domain in COMMANDS:
            if entity_id := _pick(states, entries, domain, "simulated") or _pick(states, entries, domain):
                run.command(domain, entity_id)
        for platform in ("group", "switch_as_x"):
            if entity_id := _pick(states, entries, "light", platform):
                _check_duplicate(run, entity_id, platform)

        if every:
            _every(run, states, entries)
        _check_external_change(run, states, entries)
        _check_new_device(run, socket, areas)
        _check_images(run, rest, states, areas)
        _check_forecasts(run, socket, states)
        unavailable = [entity_id for entity_id, state in states.items() if state["state"] == "unavailable"]
        run.record("unavailable entities", True, f"{len(unavailable)}")

    failures = sum(not result["ok"] for result in run.results)
    log(f"== {instance.name}: {len(run.results) - failures} passed, {failures} failed")
    return {"counts": counts, "checks": run.results, "failures": failures}


def _counts(states, entries, devices, areas, floors) -> dict[str, Any]:
    entity_list = list(entries.values())
    registry = {
        "entities": len(entity_list),
        "disabled": sum(e["disabled_by"] is not None for e in entity_list),
        "hidden": sum(e["hidden_by"] is not None for e in entity_list),
        "diagnostic": sum(e["entity_category"] == "diagnostic" for e in entity_list),
        "config": sum(e["entity_category"] == "config" for e in entity_list),
        "without_device": sum(e["device_id"] is None for e in entity_list),
        "devices": len(devices),
        "child_devices": sum(d.get("parent_device_id") is not None for d in devices.values()),
        "devices_without_area": sum(d["area_id"] is None for d in devices.values()),
        "devices_disabled": sum(d.get("disabled_by") is not None for d in devices.values()),
        "states": len(states),
        "unavailable": sum(s["state"] == "unavailable" for s in states.values()),
        "areas": len(areas),
        "floors": len(floors),
    }
    per_area: dict[str, collections.Counter] = collections.defaultdict(collections.Counter)
    device_count: collections.Counter = collections.Counter(d["area_id"] for d in devices.values())
    for entry in entity_list:
        if entry["disabled_by"] is not None:
            continue
        area_id = entry["area_id"] or (devices[entry["device_id"]]["area_id"] if entry["device_id"] in devices else None)
        per_area[area_id][entry["entity_id"].split(".", 1)[0]] += 1
    area_rows = [
        {"name": area["name"], "area_id": area["area_id"],
         "floor": floors[area["floor_id"]]["name"] if area.get("floor_id") else None,
         "devices": device_count[area["area_id"]], "entities": dict(per_area[area["area_id"]])}
        for area in areas
    ]
    area_rows.append({"name": "(no area)", "area_id": None, "floor": None,
                      "devices": device_count[None], "entities": dict(per_area[None])})
    return {
        "states_per_domain": dict(collections.Counter(entity_id.split(".", 1)[0] for entity_id in states)),
        "registry": registry,
        "areas": area_rows,
    }


def _check_duplicate(run: Verification, entity_id: str, platform: str) -> None:
    """A group or switch_as_x light switches what it stands for."""
    state = run.state(entity_id)
    members = state["attributes"].get("entity_id") or []
    if platform == "switch_as_x":
        entries = run.socket.command({"type": "config/entity_registry/list"})
        own = next(e for e in entries if e["entity_id"] == entity_id)
        members = [e["entity_id"] for e in entries if e["device_id"] == own["device_id"]
                   and e["entity_id"].startswith("switch.") and e["hidden_by"] == "integration"]
    action, changed, timeout, _ = COMMANDS["light"]
    service, data = action(state)
    run.call(service, entity_id, data)
    after, elapsed = run.wait_for(entity_id, state, changed, timeout)
    member_states = {member: run.state(member)["state"] for member in members}
    ok = after is not None and all(value == after["state"] for value in member_states.values()) and bool(members)
    run.record(f"{platform} light", ok, f"{entity_id}: {state['state']} -> {after['state'] if after else '?'}, "
               f"members {member_states}")
    if after is not None:
        run.call(action(after)[0], entity_id, {})


def _check_external_change(run: Verification, states: dict, entries: dict) -> None:
    sensor = next((entity_id for entity_id, state in states.items()
                   if entity_id.startswith("sensor.") and state["attributes"].get("device_class") == "temperature"
                   and entries.get(entity_id, {}).get("platform") == "simulated" and state["state"] != "unavailable"), None)
    if sensor is None:
        return
    before = run.state(sensor)
    value = round(float(before["state"]) + 1.5, 1)
    started = time.monotonic()
    run.call("simulated.report", sensor, {"values": {"value": value}})
    after, elapsed = run.wait_for(sensor, before, _state_changed, 3)
    run.call("simulated.report", sensor, {"values": {"value": float(before["state"])}})
    run.record("external change", after is not None and float(after["state"]) == value,
               f"{sensor}: {before['state']} -> {after['state'] if after else '?'} in {time.monotonic() - started:.2f}s")


def _check_new_device(run: Verification, socket: WebSocket, areas: list[dict]) -> None:
    area = next((a for a in areas if a.get("floor_id")), areas[0] if areas else None)
    if area is None:
        return
    spec = {"id": "verify_lamp", "name": "Verify Lamp", "manufacturer": "Simulated", "model": "New light",
            "entities": [{"platform": "light", "key": "main", "name": None, "state": {"on": False},
                          "options": {"color_modes": ["brightness"]}}]}
    result = socket.command({"type": "call_service", "domain": "simulated", "service": "add_device",
                             "service_data": {"device": spec}, "return_response": True})
    device_id = result["response"]["device_id"]
    socket.command({"type": "config/device_registry/update", "device_id": device_id, "area_id": area["area_id"]})
    entities = [e for e in socket.command({"type": "config/entity_registry/list"}) if e["device_id"] == device_id]
    device = next(d for d in socket.command({"type": "config/device_registry/list"}) if d["id"] == device_id)
    appeared = bool(entities) and device["area_id"] == area["area_id"] and bool(run.state(entities[0]["entity_id"]))
    run.call("simulated.remove_device", None, {"device": "verify_lamp"})
    gone, _ = run.wait_for(entities[0]["entity_id"], {}, lambda _, after: after is None, 5) if entities else (None, 0)
    remaining = [e for e in socket.command({"type": "config/entity_registry/list"}) if e["device_id"] == device_id]
    removed = not remaining and gone is not None
    run.record("device added in area", appeared and removed,
               f"{[e['entity_id'] for e in entities]} in {area['name']!r}, removed again: {removed}")


def _check_images(run: Verification, rest: Rest, states: dict, areas: list[dict]) -> None:
    for area in areas:
        if area.get("picture"):
            data = rest.get(area["picture"])
            run.record("area picture", data[:2] == b"\xff\xd8", f"{area['name']}: {area['picture']} {len(data)} bytes")
    for entity_id, state in states.items():
        if entity_id.startswith("camera.") and state["state"] != "unavailable":
            data = rest.get(state["attributes"]["entity_picture"])
            run.record("camera still", data[:2] == b"\xff\xd8", f"{entity_id}: {len(data)} bytes")


def forecasts(socket: WebSocket, entity_id: str) -> dict[str, list[dict[str, Any]]]:
    """The first daily and hourly forecast a weather/subscribe_forecast subscription delivers."""
    result = {}
    for kind in ("daily", "hourly"):
        subscription = socket.subscribe({"type": "weather/subscribe_forecast", "entity_id": entity_id, "forecast_type": kind})
        events = socket.events(subscription, 5)
        socket.command({"type": "unsubscribe_events", "subscription": subscription})
        result[kind] = events[0]["forecast"] if events else []
    return result


def _check_forecasts(run: Verification, socket: WebSocket, states: dict) -> None:
    for entity_id in [e for e in states if e.startswith("weather.")]:
        result = forecasts(socket, entity_id)
        daily, hourly = result["daily"], result["hourly"]
        run.record("forecast", bool(daily) and bool(hourly),
                   f"{entity_id}: {len(daily)} daily from {daily[0]['datetime'] if daily else '-'}, "
                   f"{len(hourly)} hourly from {hourly[0]['datetime'] if hourly else '-'}")

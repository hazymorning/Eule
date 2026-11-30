"""Two scripted Home Assistant instances for verification: tidy (port 8123) and grown (port 8124).

Needs Docker and python3 only. Access tokens are written to
$HOME_ASSISTANT_INSTANCES_DIR/<instance>.access_token (default /tmp/home-assistant-instances).
The owner account is fixed and test-only: see instance.py.
"""

from __future__ import annotations

import argparse
import json
import re
import sys
import unicodedata
from pathlib import Path
from typing import TYPE_CHECKING, Any

import catalog
import grown
import tidy
from connection import HomeAssistantError, WebSocket
from instance import INSTANCES_DIR, Instance, ensure_docker, log, wait_until

if TYPE_CHECKING:
    from collections.abc import Callable

INSTANCES = {"tidy": (tidy, 8123), "grown": (grown, 8124)}

NEW_DEVICES = {
    "light": lambda: [catalog.light(("color_temp", "hs"), 200, on=False), catalog.identify()],
    "switch": lambda: [catalog.switch(on=False), catalog.power(0.0)],
    "sensor": lambda: [catalog.temperature(21.5), catalog.humidity(48), catalog.battery(100)],
    "contact": lambda: [catalog.binary("main", None, "door", on=False), catalog.battery(100)],
    "motion": lambda: [catalog.binary("main", None, "motion", on=False), catalog.battery(100)],
    "thermostat": lambda: [catalog.thermostat(20.0, 21.0)],
    "cover": lambda: [catalog.cover(100, "shade", 8)],
    "lock": lambda: [catalog.lock("locked")],
    "speaker": lambda: [
        catalog.player("idle", tracks=[{"title": "New Track", "artist": "Simulated", "duration": 200}]),
    ],
}

# The value a bare set-state argument sets, by domain.
MAIN_VALUE = {
    "sensor": "value", "binary_sensor": "on", "light": "on", "switch": "on", "fan": "on",
    "cover": "position", "valve": "position", "lock": "state", "media_player": "state",
    "climate": "current_temperature", "vacuum": "activity", "weather": "condition", "event": "event_type",
}


def instances(name: str) -> list[Instance]:
    names = list(INSTANCES) if name == "all" else [name]
    return [Instance(n, *INSTANCES[n]) for n in names]


def slug(text: str) -> str:
    ascii_text = unicodedata.normalize("NFKD", text).encode("ascii", "ignore").decode()
    return re.sub(r"[^a-z0-9]+", "_", ascii_text.lower()).strip("_")


def parse_value(text: str) -> Any:
    lowered = text.lower()
    if lowered in ("on", "true"):
        return True
    if lowered in ("off", "false"):
        return False
    try:
        return json.loads(text)
    except json.JSONDecodeError:
        return text


def command_reset(args: argparse.Namespace) -> None:
    for instance in instances(args.instance):
        instance.reset()


def command_start(args: argparse.Namespace) -> None:
    for instance in instances(args.instance):
        instance.start()
        log(f"[{instance.name}] running on {instance.address}")


def command_stop(args: argparse.Namespace) -> None:
    for instance in instances(args.instance):
        instance.stop()
        log(f"[{instance.name}] stopped")


def command_show(args: argparse.Namespace) -> None:
    ensure_docker()
    for instance in instances(args.instance):
        if not instance.running():
            log(f"{instance.name}: not running ({instance.address})")
            continue
        try:
            rest = instance.rest()
            config = rest.get("/api/config", timeout=5)
            states = rest.get("/api/states")
            with instance.socket() as socket:
                floors, areas, devices = (len(socket.command({"type": f"config/{registry}_registry/list"}))
                                          for registry in ("floor", "area", "device"))
        except (HomeAssistantError, OSError) as error:
            log(f"{instance.name}: container up, Home Assistant not ready ({error})")
            continue
        unavailable = sum(state["state"] == "unavailable" for state in states)
        log(f"{instance.name}: {config['state']} Home Assistant {config['version']} at {instance.address}, "
            f"{floors} floors, {areas} areas, {devices} devices, {len(states)} states ({unavailable} unavailable), "
            f"access token {instance.access_token_path}")


def command_add_device(args: argparse.Namespace) -> None:
    instance = instances(args.instance)[0]
    simulated_id = args.id or slug(args.name)
    spec = catalog.device(simulated_id, args.name, *NEW_DEVICES[args.kind](), manufacturer="Simulated",
                          model=f"New {args.kind}")
    with instance.socket() as socket:
        areas = {area["name"]: area["area_id"] for area in socket.command({"type": "config/area_registry/list"})}
        if args.area and args.area not in areas and args.area not in areas.values():
            raise HomeAssistantError(f"No area {args.area!r}; areas: {', '.join(areas)}")
        area_id = areas.get(args.area, args.area)
        if args.area and args.area_when == "created":
            spec["suggested_area"] = next(name for name, value in areas.items() if value == area_id)
        result = socket.call_service("simulated.add_device", data={"device": spec}, return_response=True)
        device_id = result["response"]["device_id"]
        if args.area and args.area_when == "after":
            socket.command({"type": "config/device_registry/update", "device_id": device_id, "area_id": area_id})
        entity_ids = wait_until(
            lambda: [e["entity_id"] for e in socket.command({"type": "config/entity_registry/list"})
                     if e["device_id"] == device_id] or None, 30, "the new entities")
    print(json.dumps({"simulated_id": simulated_id, "device_id": device_id, "area_id": area_id,
                      "entity_ids": entity_ids}, indent=1))


def command_remove_device(args: argparse.Namespace) -> None:
    instance = instances(args.instance)[0]
    with instance.socket() as socket:
        socket.call_service("simulated.remove_device", data={"device": args.device})
    log(f"[{instance.name}] removed {args.device}")


def command_set_state(args: argparse.Namespace) -> None:
    instance = instances(args.instance)[0]
    values = {}
    if args.value is not None:
        values[MAIN_VALUE[args.entity_id.split(".", 1)[0]]] = parse_value(args.value)
    for pair in args.set or []:
        key, _, value = pair.partition("=")
        values[key] = parse_value(value)
    with instance.socket() as socket:
        socket.call_service("simulated.report", args.entity_id, {"values": values})
    state = instance.rest().get(f"/api/states/{args.entity_id}")
    print(json.dumps({"entity_id": state["entity_id"], "state": state["state"]}))


def command_set_available(args: argparse.Namespace) -> None:
    instance = instances(args.instance)[0]
    with instance.socket() as socket:
        socket.call_service("simulated.set_available",
                            data={"device": args.device, "available": args.availability == "on"})
    log(f"[{instance.name}] {args.device} {'available' if args.availability == 'on' else 'unavailable'}")


def command_call(args: argparse.Namespace) -> None:
    instance = instances(args.instance)[0]
    with instance.socket() as socket:
        socket.call_service(args.service, args.entity_id, json.loads(args.data or "{}"))
    if args.entity_id:
        state = instance.rest().get(f"/api/states/{args.entity_id}")
        print(json.dumps({"entity_id": state["entity_id"], "state": state["state"]}))


def command_ws(args: argparse.Namespace) -> None:
    instance = instances(args.instance)[0]
    with instance.socket() as socket:
        print(json.dumps(socket.command(json.loads(args.message)), indent=1, ensure_ascii=False))


def forecasts(socket: WebSocket, entity_id: str) -> dict[str, list[dict[str, Any]]]:
    """Return the first daily and hourly forecast that a weather/subscribe_forecast subscription delivers."""
    result = {}
    for kind in ("daily", "hourly"):
        subscription = socket.subscribe({"type": "weather/subscribe_forecast", "entity_id": entity_id,
                                         "forecast_type": kind})
        events = socket.events(subscription, 5)
        socket.command({"type": "unsubscribe_events", "subscription": subscription})
        result[kind] = events[0]["forecast"] if events else []
    return result


def redact(match: re.Match) -> str:
    """Replace a rotating camera or media access token, so that fixtures carry none."""
    return f"{match[1]}redacted{match[2]}" if match[1] else f"{match[3]}redacted"


def command_export(args: argparse.Namespace) -> None:
    for instance in instances(args.instance):
        out = Path(args.out or INSTANCES_DIR / "fixtures") / instance.name
        out.mkdir(parents=True, exist_ok=True)
        rest = instance.rest()
        with instance.socket() as socket:
            commands = [
                "get_config", "config/floor_registry/list", "config/area_registry/list",
                "config/device_registry/list", "config/entity_registry/list",
                "config/entity_registry/list_for_display", "config/label_registry/list", "get_states",
            ]
            data = {command.removeprefix("config/").replace("/", "_"): socket.command({"type": command})
                    for command in commands}
            weather_ids = [s["entity_id"] for s in data["get_states"] if s["entity_id"].startswith("weather.")]
            data["weather_subscribe_forecast"] = {entity_id: forecasts(socket, entity_id) for entity_id in weather_ids}
        for name, value in data.items():
            text = json.dumps(value, indent=1, ensure_ascii=False, sort_keys=True)
            text = re.sub(r'("access_token": ")[0-9a-f]+(")|(token=)[0-9a-f]+', redact, text)
            (out / f"{name}.json").write_text(text + "\n")
        media = out / "images"
        media.mkdir(exist_ok=True)
        for area in data["area_registry_list"]:
            if area.get("picture"):
                (media / f"area-{area['area_id']}.jpg").write_bytes(rest.get(area["picture"]))
                original = area["picture"].rsplit("/", 1)[0] + "/original"
                (media / f"area-{area['area_id']}-original.jpg").write_bytes(rest.get(original))
        for state in data["get_states"]:
            picture = state["attributes"].get("entity_picture")
            available = state["state"] != "unavailable"
            if state["entity_id"].startswith(("camera.", "media_player.")) and picture and available:
                (media / f"{state['entity_id']}.jpg").write_bytes(rest.get(picture))
        log(f"[{instance.name}] exported {', '.join(data)} and {len(list(media.iterdir()))} images to {out}")


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    commands = parser.add_subparsers(dest="command", required=True)
    every = {"choices": [*INSTANCES, "all"], "help": "tidy, grown or all"}
    one = {"choices": list(INSTANCES), "help": "tidy or grown"}

    def command(name: str, run: Callable[[argparse.Namespace], None], description: str,
                **instance: Any) -> argparse.ArgumentParser:
        sub = commands.add_parser(name, help=description)
        sub.add_argument("instance", **instance)
        sub.set_defaults(run=run)
        return sub

    command("reset", command_reset, "build an instance from nothing into its scripted state", **every)
    command("start", command_start, "start a stopped instance and wait until it runs", **every)
    command("stop", command_stop, "stop an instance, keeping its data", **every)
    command("show", command_show, "show whether instances run, with registry and state counts",
            nargs="?", default="all", **every)

    sub = command("add-device", command_add_device, "create a device on a running instance, in an area", **one)
    sub.add_argument("kind", choices=sorted(NEW_DEVICES))
    sub.add_argument("name", help="device name as Home Assistant shows it")
    sub.add_argument("--area", help="area name or id")
    sub.add_argument("--area-when", choices=["after", "created"], default="after",
                     help="assign the area after creation like the frontend (default), or suggest it at creation")
    sub.add_argument("--id", help="simulated device id (default: derived from the name)")
    sub = command("remove-device", command_remove_device, "remove a simulated device and its entities", **one)
    sub.add_argument("device", help="simulated device id")

    sub = command("set-state", command_set_state, "change a simulated entity as if the device itself reported it",
                  **one)
    sub.add_argument("entity_id")
    sub.add_argument("value", nargs="?", help="main value: sensor value, on/off, position, lock state, ...")
    sub.add_argument("--set", action="append", metavar="KEY=VALUE", help="any state key, value as JSON or on/off")
    sub = command("set-available", command_set_available, "make a simulated device unavailable or available again",
                  **one)
    sub.add_argument("device", help="simulated device id")
    sub.add_argument("availability", choices=["on", "off"])
    sub = command("call", command_call, "call a service as the Home Assistant frontend would", **one)
    sub.add_argument("service", help="domain.service, e.g. light.toggle")
    sub.add_argument("entity_id", nargs="?")
    sub.add_argument("--data", help="service data as JSON")

    sub = command("export", command_export, "write registries, states, config, forecasts and images as fixtures, "
                                            "one JSON file per command, named after it", **every)
    sub.add_argument("--out", help=f"directory, one subdirectory per instance (default {INSTANCES_DIR}/fixtures)")
    sub = command("ws", command_ws, "send one WebSocket command and print the result", **one)
    sub.add_argument("message", help='JSON, e.g. \'{"type": "config/area_registry/list"}\'')

    args = parser.parse_args()
    try:
        args.run(args)
    except HomeAssistantError as error:
        sys.exit(f"error: {error}")


if __name__ == "__main__":
    main()

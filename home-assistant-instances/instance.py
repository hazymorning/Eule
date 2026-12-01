"""One instance: its container, onboarding and population from a home module."""

from __future__ import annotations

import json
import os
import shutil
import subprocess
import tempfile
import time
from functools import partial
from pathlib import Path
from typing import TYPE_CHECKING, Any

from connection import HomeAssistantError, Rest, WebSocket

if TYPE_CHECKING:
    from collections.abc import Callable

IMAGE = "ghcr.io/home-assistant/home-assistant:2026.11.3"
# A fixed default, so that the render harness finds the access tokens without configuration.
INSTANCES_DIR = Path(os.environ.get("HOME_ASSISTANT_INSTANCES_DIR", "/tmp/home-assistant-instances"))  # noqa: S108
HERE = Path(__file__).resolve().parent

# Fixed credentials of the test-only owner account in both instances.
OWNER_USERNAME = "owner"
OWNER_PASSWORD = "owner-test-password"  # noqa: S105

CONFIGURATION = """\
default_config:
simulated:
logger:
  default: warning
recorder:
  purge_keep_days: 3
automation: !include automations.yaml
script: !include scripts.yaml
scene: !include scenes.yaml
group: !include groups.yaml
template: !include templates.yaml
"""

# Integrations onboarding adds that need the internet; removed to keep instances repeatable.
NETWORK_INTEGRATIONS = ("met", "radio_browser")

# Seconds between attempts to pull the image; the attempt after the last pause is the last one.
PULL_PAUSES = (10, 30, 60)


def docker(*args: str, check: bool = True) -> subprocess.CompletedProcess:
    result = subprocess.run(["docker", *args], capture_output=True, check=False)
    if check and result.returncode != 0:
        raise HomeAssistantError(f"docker {' '.join(args[:2])}: {result.stderr.decode().strip()}")
    return result


def ensure_docker() -> None:
    """Start dockerd in the background when it is not running and this process may."""
    if docker("info", check=False).returncode == 0:
        return
    if os.geteuid() != 0 or shutil.which("dockerd") is None:
        raise HomeAssistantError("Docker is not running")
    INSTANCES_DIR.mkdir(parents=True, exist_ok=True)
    with (INSTANCES_DIR / "dockerd.log").open("ab") as log:
        subprocess.Popen(["dockerd"], stdout=log, stderr=log, start_new_session=True)
    wait_until(lambda: docker("info", check=False).returncode == 0, 60, "dockerd")


def pull_image() -> None:
    """Pull the image unless it is here. A registry drops a download now and then; Docker keeps the finished layers."""
    if docker("image", "inspect", IMAGE, check=False).returncode == 0:
        return
    for pause in PULL_PAUSES:
        result = docker("pull", IMAGE, check=False)
        if result.returncode == 0:
            return
        log(f"pulling {IMAGE} failed, trying again in {pause} s: {result.stderr.decode().strip()}")
        time.sleep(pause)
    docker("pull", IMAGE)


def wait_until(condition: Callable[[], Any], timeout: float, what: str, interval: float = 1.0) -> Any:
    deadline = time.monotonic() + timeout
    while time.monotonic() < deadline:
        try:
            if result := condition():
                return result
        except (OSError, HomeAssistantError):
            pass
        time.sleep(interval)
    raise HomeAssistantError(f"Timed out after {timeout:.0f}s waiting for {what}")


def log(message: str) -> None:
    print(message, flush=True)


class Instance:
    def __init__(self, name: str, home: Any, port: int) -> None:
        self.name = name
        self.home = home
        self.port = port
        self.container = f"home-assistant-{name}"
        self.volume = f"home-assistant-{name}"
        self.address = f"http://127.0.0.1:{port}"
        self.client_id = f"{self.address}/"
        self.access_token_path = INSTANCES_DIR / f"{name}.access_token"

    def access_token(self) -> str:
        try:
            return self.access_token_path.read_text().strip()
        except FileNotFoundError:
            raise HomeAssistantError(
                f"No access token at {self.access_token_path}; run: instances.py reset {self.name}") from None

    def rest(self) -> Rest:
        return Rest(self.address, self.access_token())

    def socket(self) -> WebSocket:
        return WebSocket(self.address, self.access_token())

    def running(self) -> bool:
        result = docker("inspect", "-f", "{{.State.Running}}", self.container, check=False)
        return result.stdout.decode().strip() == "true"

    def wait_running(self, timeout: float = 240) -> None:
        rest = self.rest()
        wait_until(lambda: rest.get("/api/config", timeout=5).get("state") == "RUNNING", timeout,
                   f"{self.name} to run")

    def stop(self) -> None:
        docker("stop", "-t", "60", self.container)

    def start(self) -> None:
        ensure_docker()
        docker("start", self.container)
        self.wait_running()

    def remove(self) -> None:
        docker("rm", "-f", self.container, check=False)
        docker("volume", "rm", "-f", self.volume, check=False)
        self.access_token_path.unlink(missing_ok=True)

    def reset(self) -> None:
        """Build the instance from nothing: container, onboarding, population."""
        ensure_docker()
        started = time.monotonic()
        log(f"[{self.name}] removing old container and data")
        self.remove()
        INSTANCES_DIR.mkdir(parents=True, exist_ok=True)
        pull_image()
        docker("volume", "create", self.volume)
        docker("create", "--name", self.container, "--restart", "unless-stopped", "--stop-timeout", "60",
               "-p", f"127.0.0.1:{self.port}:8123", "-e", "TZ=Europe/Berlin", "-v", f"{self.volume}:/config", IMAGE)
        with tempfile.TemporaryDirectory() as staging:
            self._write_config(Path(staging))
            docker("cp", f"{staging}/.", f"{self.container}:/config/")
        docker("start", self.container)
        log(f"[{self.name}] waiting for Home Assistant on {self.address}")
        wait_until(lambda: Rest(self.address).get("/api/onboarding", timeout=5), 240, f"{self.name} to answer")
        self._onboard()
        self._populate()
        log(f"[{self.name}] ready in {time.monotonic() - started:.0f}s: {self.address}, "
            f"access token {self.access_token_path}")

    def _write_config(self, staging: Path) -> None:
        (staging / "configuration.yaml").write_text(CONFIGURATION)
        for name, empty in (("automations.yaml", "[]"), ("scripts.yaml", "{}"), ("scenes.yaml", "[]"),
                            ("groups.yaml", "{}")):
            (staging / name).write_text(empty + "\n")
        (staging / "templates.yaml").write_text(json.dumps(getattr(self.home, "TEMPLATES", []), indent=1) + "\n")
        spec = {"devices": self.home.DEVICES, "entities": getattr(self.home, "ENTITIES", [])}
        (staging / "simulated_devices.json").write_text(json.dumps(spec, indent=1, ensure_ascii=False))
        shutil.copytree(HERE / "custom_components", staging / "custom_components",
                        ignore=shutil.ignore_patterns("__pycache__"))

    def _onboard(self) -> None:
        log(f"[{self.name}] onboarding owner {OWNER_USERNAME!r}")
        anonymous = Rest(self.address)
        code = anonymous.post("/api/onboarding/users", {
            "client_id": self.client_id, "name": self.home.OWNER, "username": OWNER_USERNAME,
            "password": OWNER_PASSWORD, "language": self.home.LANGUAGE,
        })["auth_code"]
        access_token = anonymous.post_form("/auth/token", {
            "grant_type": "authorization_code", "code": code, "client_id": self.client_id,
        })["access_token"]
        owner = Rest(self.address, access_token)
        with WebSocket(self.address, access_token) as socket:
            socket.command({"type": "config/core/update", **self.home.LOCATION})
            owner.post("/api/onboarding/core_config", {})
            owner.post("/api/onboarding/analytics", {})
            owner.post("/api/onboarding/integration", {"client_id": self.client_id, "redirect_uri": self.client_id})
            long_lived_access_token = socket.command({"type": "auth/long_lived_access_token",
                                                      "client_name": "home-assistant-instances", "lifespan": 3650})
        self.access_token_path.write_text(long_lived_access_token + "\n")
        self.access_token_path.chmod(0o600)

    def _populate(self) -> None:
        rest = self.rest()
        with self.socket() as socket:
            expected = sum(len(d["entities"]) for d in self.home.DEVICES) + len(getattr(self.home, "ENTITIES", []))
            wait_until(lambda: len(self._simulated_entries(socket)) >= expected, 120, f"{expected} simulated entities")
            self._drop_network_integrations(rest)
            log(f"[{self.name}] floors and areas")
            floors = {floor["name"]: socket.command({"type": "config/floor_registry/create", **floor})["floor_id"]
                      for floor in getattr(self.home, "FLOORS", [])}
            areas = self._areas(socket, rest, floors)
            log(f"[{self.name}] devices and entities")
            entries = self._simulated_entries(socket)
            disabled_at = time.monotonic() if self._tweak_devices(socket, entries, areas) else None
            log(f"[{self.name}] helpers")
            self._create_helpers(socket, rest, areas)
            extras = self.home.extras(lambda unique_id: entries[unique_id]["entity_id"])
            log(f"[{self.name}] groups and switch_as_x")
            self._create_groups(socket, rest, extras, areas)
            log(f"[{self.name}] scenes, scripts, automations")
            self._create_scenes_scripts_automations(socket, rest, extras, areas)
            if extras["legacy_groups"]:
                self._write_legacy_groups(socket, extras["legacy_groups"])
            self._finish_areas(socket, entries, areas)
        if disabled_at is not None:
            # Disabling entities makes Home Assistant reload the integration 30 s later; let it pass.
            remaining = disabled_at + 33 - time.monotonic()
            if remaining > 0:
                log(f"[{self.name}] waiting {remaining:.0f}s for the reload after disabling entities")
                time.sleep(remaining)
            with self.socket() as socket:
                wait_until(lambda: self._simulation_loaded(socket), 60, "simulated devices after reload")
        self.wait_running()

    def _tweak_devices(self, socket: WebSocket, entries: dict[str, dict[str, Any]], areas: dict[str, str]) -> bool:
        """Apply what a user changed on the simulated devices and entities; return whether any was disabled."""
        devices = {
            identifier[1]: device["id"]
            for device in socket.command({"type": "config/device_registry/list"})
            for identifier in device["identifiers"]
            if identifier[0] == "simulated"
        }
        disabled = False
        for spec in self.home.DEVICES:
            fields: dict[str, Any] = {}
            if area := spec.get("area"):
                fields["area_id"] = areas[area]
            if spec.get("disabled"):
                fields["disabled_by"] = "user"
                disabled = True
            if spec.get("rename"):
                fields["name_by_user"] = spec["rename"]
            if fields:
                socket.command({"type": "config/device_registry/update", "device_id": devices[spec["id"]], **fields})
            for entity in spec["entities"]:
                disabled |= self._tweak(socket, entries[f"{spec['id']}-{entity['key']}"]["entity_id"], entity, areas)
        for entity in getattr(self.home, "ENTITIES", []):
            disabled |= self._tweak(socket, entries[entity["key"]]["entity_id"], entity, areas)
        return disabled

    def _create_helpers(self, socket: WebSocket, rest: Rest, areas: dict[str, str]) -> None:
        for helper in getattr(self.home, "HELPERS", []):
            fields = {key: value for key, value in helper.items() if key not in ("domain", "area", "hidden", "rename")}
            created = socket.command({"type": f"{helper['domain']}/create", **fields})
            entity_id = f"{helper['domain']}.{created['id']}"
            wait_until(partial(rest.get, f"/api/states/{entity_id}"), 30, entity_id)
            self._tweak(socket, entity_id, helper, areas)

    def _create_groups(self, socket: WebSocket, rest: Rest, extras: dict[str, Any], areas: dict[str, str]) -> None:
        for group in extras["light_groups"]:
            entry = self._flow(rest, "group", [
                {"next_step_id": "light"},
                {"name": group["name"], "entities": group["members"],
                 "hide_members": group.get("hide_members", False), "all": False},
            ])
            self._tweak(socket, self._entity_of_entry(socket, entry["entry_id"]), group, areas)
        for wrapped in extras["switch_as_x"]:
            entry = self._flow(rest, "switch_as_x", [
                {"entity_id": wrapped["switch"], "invert": False, "target_domain": wrapped.get("target", "light")},
            ])
            self._tweak(socket, self._entity_of_entry(socket, entry["entry_id"]), wrapped, areas)

    def _create_scenes_scripts_automations(self, socket: WebSocket, rest: Rest, extras: dict[str, Any],
                                           areas: dict[str, str]) -> None:
        created = []
        for scene in extras["scenes"]:
            body = {key: value for key, value in scene.items() if key != "area"}
            rest.post(f"/api/config/scene/config/{scene['id']}", body)
            created.append(("homeassistant", scene["id"], scene))
        for script in extras["scripts"]:
            body = {key: value for key, value in script.items() if key not in ("id", "area")}
            rest.post(f"/api/config/script/config/{script['id']}", body)
            created.append(("script", script["id"], script))
        for automation in extras["automations"]:
            body = {key: value for key, value in automation.items() if key not in ("area", "enabled")}
            rest.post(f"/api/config/automation/config/{automation['id']}", body)
            created.append(("automation", automation["id"], automation))
        for platform, unique_id, spec in created:
            entity_id = wait_until(partial(self._entity_by_unique_id, socket, platform, unique_id), 30, unique_id)
            self._tweak(socket, entity_id, spec, areas)
            if spec.get("enabled") is False:
                socket.call_service("automation.turn_off", entity_id)

    def _write_legacy_groups(self, socket: WebSocket, groups: dict[str, Any]) -> None:
        with tempfile.TemporaryDirectory() as staging:
            path = Path(staging) / "groups.yaml"
            path.write_text(json.dumps(groups, indent=1, ensure_ascii=False) + "\n")
            docker("cp", str(path), f"{self.container}:/config/groups.yaml")
        socket.call_service("group.reload")

    def _finish_areas(self, socket: WebSocket, entries: dict[str, dict[str, Any]], areas: dict[str, str]) -> None:
        """Name each area's temperature and humidity sensors and put the areas in the home's order."""
        for spec in getattr(self.home, "AREAS", []):
            sensors = {f"{key}_entity_id": entries[spec[key]]["entity_id"] for key in ("temperature", "humidity")
                       if key in spec}
            if sensors:
                socket.command({"type": "config/area_registry/update", "area_id": areas[spec["name"]], **sensors})
        ordered = [areas[spec["name"]] for spec in getattr(self.home, "AREAS", [])]
        others = [area["area_id"] for area in socket.command({"type": "config/area_registry/list"})
                  if area["area_id"] not in ordered]
        socket.command({"type": "config/area_registry/reorder", "area_ids": ordered + others})

    def _simulated_entries(self, socket: WebSocket) -> dict[str, dict[str, Any]]:
        return {
            entry["unique_id"]: entry
            for entry in socket.command({"type": "config/entity_registry/list"})
            if entry["platform"] == "simulated"
        }

    def _simulation_loaded(self, socket: WebSocket) -> bool:
        entries = socket.command({"type": "config_entries/get", "domain": "simulated"})
        return bool(entries) and entries[0]["state"] == "loaded"

    def _entity_by_unique_id(self, socket: WebSocket, platform: str, unique_id: str) -> str | None:
        for entry in socket.command({"type": "config/entity_registry/list"}):
            if entry["platform"] == platform and entry["unique_id"] == unique_id:
                return entry["entity_id"]
        return None

    def _entity_of_entry(self, socket: WebSocket, entry_id: str) -> str:
        def find() -> str | None:
            for entry in socket.command({"type": "config/entity_registry/list"}):
                if entry["config_entry_id"] == entry_id:
                    return entry["entity_id"]
            return None
        return wait_until(find, 30, f"entity of config entry {entry_id}")

    def _tweak(self, socket: WebSocket, entity_id: str, spec: dict[str, Any], areas: dict[str, str]) -> bool:
        """Apply what a user changed on the entity; return whether it was disabled."""
        fields: dict[str, Any] = {}
        if area := spec.get("area"):
            fields["area_id"] = areas[area]
        if spec.get("hidden"):
            fields["hidden_by"] = "user"
        if spec.get("disabled"):
            fields["disabled_by"] = "user"
        if spec.get("rename"):
            fields["name"] = spec["rename"]
        if fields:
            socket.command({"type": "config/entity_registry/update", "entity_id": entity_id, **fields})
        return bool(spec.get("disabled"))

    def _flow(self, rest: Rest, handler: str, steps: list[dict[str, Any]]) -> dict[str, Any]:
        result = rest.post("/api/config/config_entries/flow", {"handler": handler, "show_advanced_options": False})
        for step in steps:
            result = rest.post(f"/api/config/config_entries/flow/{result['flow_id']}", step)
        if result.get("type") != "create_entry":
            raise HomeAssistantError(f"{handler} flow ended with {result}")
        return result["result"]

    def _drop_network_integrations(self, rest: Rest) -> None:
        def present() -> list[dict[str, Any]] | None:
            entries = [e for e in rest.get("/api/config/config_entries/entry") if e["domain"] in NETWORK_INTEGRATIONS]
            return entries if len(entries) == len(NETWORK_INTEGRATIONS) else None
        try:
            entries = wait_until(present, 45, "onboarding integrations")
        except HomeAssistantError:
            entries = [e for e in rest.get("/api/config/config_entries/entry") if e["domain"] in NETWORK_INTEGRATIONS]
        for entry in entries:
            rest.delete(f"/api/config/config_entries/entry/{entry['entry_id']}")

    def _areas(self, socket: WebSocket, rest: Rest, floors: dict[str, str]) -> dict[str, str]:
        existing = {area["name"]: area["area_id"] for area in socket.command({"type": "config/area_registry/list"})}
        areas = dict(existing)
        for spec in getattr(self.home, "AREAS", []):
            fields: dict[str, Any] = {key: spec[key] for key in ("icon", "aliases") if key in spec}
            if floor := spec.get("floor"):
                fields["floor_id"] = floors[floor]
            if picture := spec.get("picture"):
                fields["picture"] = self._upload_picture(rest, picture)
            source = spec.get("rename_from", spec["name"])
            if source in existing:
                area = socket.command({"type": "config/area_registry/update", "area_id": existing[source],
                                       "name": spec["name"], **fields})
            else:
                area = socket.command({"type": "config/area_registry/create", "name": spec["name"], **fields})
            areas[spec["name"]] = area["area_id"]
        for name in getattr(self.home, "REMOVED_AREAS", []):
            socket.command({"type": "config/area_registry/delete", "area_id": existing[name]})
            areas.pop(name)
        return areas

    def _upload_picture(self, rest: Rest, kind: str) -> str:
        """Upload a drawn room picture as the frontend does and return the URL it stores."""
        data = docker("exec", self.container, "python3", "-I", "/config/custom_components/simulated/pictures.py",
                      kind).stdout
        image = rest.upload("/api/image/upload", "file", f"{kind}.jpg", data, "image/jpeg")
        return f"/api/image/serve/{image['id']}/512x512"

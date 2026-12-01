"""Simulated devices for verification, described by simulated_devices.json in the config directory.

Entities keep their state in a plain dict, change it when commanded, restore it after
a restart, and take device-side changes through the simulated.report service.
"""

from __future__ import annotations

import json
from pathlib import Path
from typing import TYPE_CHECKING, Any

import probatio
from homeassistant.config_entries import SOURCE_IMPORT, ConfigEntry
from homeassistant.const import Platform
from homeassistant.core import HomeAssistant, ServiceCall, SupportsResponse, callback
from homeassistant.exceptions import HomeAssistantError
from homeassistant.helpers import (
    config_validation as cv,
    device_registry as dr,
    entity_registry as er,
)

from .const import DOMAIN

if TYPE_CHECKING:
    from homeassistant.helpers.entity_platform import AddConfigEntryEntitiesCallback
    from homeassistant.helpers.typing import ConfigType

    from .entity import SimulatedEntity

SPEC_FILE = "simulated_devices.json"

PLATFORMS = [
    Platform.BINARY_SENSOR,
    Platform.BUTTON,
    Platform.CALENDAR,
    Platform.CAMERA,
    Platform.CLIMATE,
    Platform.COVER,
    Platform.EVENT,
    Platform.FAN,
    Platform.LIGHT,
    Platform.LOCK,
    Platform.MEDIA_PLAYER,
    Platform.NUMBER,
    Platform.REMOTE,
    Platform.SELECT,
    Platform.SENSOR,
    Platform.SWITCH,
    Platform.UPDATE,
    Platform.VACUUM,
    Platform.VALVE,
    Platform.WEATHER,
]

CONFIG_SCHEMA = cv.empty_config_schema(DOMAIN)

type SimulationConfigEntry = ConfigEntry[Simulation]


class Simulation:
    """The devices of one instance and the platforms that render them."""

    def __init__(self, hass: HomeAssistant, entry: ConfigEntry, spec: dict[str, Any]) -> None:
        self.hass = hass
        self.entry = entry
        self.spec = spec
        self.spec.setdefault("devices", [])
        self.spec.setdefault("entities", [])
        self.device_ids: dict[str, str] = {}
        self._platforms: dict[str, tuple[AddConfigEntryEntitiesCallback, type[SimulatedEntity]]] = {}
        self._entities: dict[str, SimulatedEntity] = {}

    def device(self, simulated_id: str) -> dict[str, Any]:
        for device in self.spec["devices"]:
            if device["id"] == simulated_id:
                return device
        raise HomeAssistantError(f"No simulated device {simulated_id}")

    @callback
    def register_devices(self, devices: list[dict[str, Any]]) -> None:
        """Register devices in spec order so hubs and parents exist before the rest."""
        registry = dr.async_get(self.hass)
        for device in devices:
            identifiers = {(DOMAIN, device["id"])}
            if parent := device.get("parent"):
                entry = registry.async_get_or_create_child_from_info(
                    config_entry_id=self.entry.entry_id,
                    device_info=dr.ChildDeviceInfo(
                        identifiers=identifiers,
                        name=device["name"],
                        parent_device_id=self.device_ids[parent],
                    ),
                )
            else:
                info: dict[str, Any] = {
                    key: device[key]
                    for key in (
                        "configuration_url",
                        "hw_version",
                        "manufacturer",
                        "model",
                        "model_id",
                        "serial_number",
                        "suggested_area",
                        "sw_version",
                    )
                    if key in device
                }
                if "entry_type" in device:
                    info["entry_type"] = dr.DeviceEntryType(device["entry_type"])
                if "mac" in device:
                    info["connections"] = {(dr.CONNECTION_NETWORK_MAC, device["mac"])}
                if via := device.get("via"):
                    info["via_device_id"] = self.device_ids[via]
                entry = registry.async_get_or_create_from_info(
                    config_entry_id=self.entry.entry_id,
                    device_info=dr.DeviceInfo(
                        identifiers=identifiers, name=device["name"], **info,
                    ),
                )
            self.device_ids[device["id"]] = entry.id

    @callback
    def add_platform(
        self,
        platform: str,
        add_entities: AddConfigEntryEntitiesCallback,
        factory: type[SimulatedEntity],
    ) -> None:
        self._platforms[platform] = (add_entities, factory)
        entities = [
            factory(self, device, spec)
            for device in self.spec["devices"]
            for spec in device.get("entities", [])
            if spec["platform"] == platform
        ]
        entities += [
            factory(self, None, spec)
            for spec in self.spec["entities"]
            if spec["platform"] == platform
        ]
        if entities:
            add_entities(entities)

    @callback
    def track(self, entity: SimulatedEntity) -> None:
        self._entities[entity.unique_id] = entity

    @callback
    def untrack(self, entity: SimulatedEntity) -> None:
        self._entities.pop(entity.unique_id, None)

    def entity(self, entity_id: str) -> SimulatedEntity:
        entry = er.async_get(self.hass).async_get(entity_id)
        if entry is None or entry.platform != DOMAIN or entry.unique_id not in self._entities:
            raise HomeAssistantError(f"{entity_id} is not a loaded simulated entity")
        return self._entities[entry.unique_id]

    def loaded(self, unique_id: str) -> SimulatedEntity | None:
        return self._entities.get(unique_id)

    def entities_of(self, simulated_id: str) -> list[SimulatedEntity]:
        return [
            entity
            for entity in self._entities.values()
            if entity.device_spec is not None and entity.device_spec["id"] == simulated_id
        ]

    async def save(self) -> None:
        text = json.dumps(self.spec, indent=1, ensure_ascii=False)
        await self.hass.async_add_executor_job(_write, self.hass.config.path(SPEC_FILE), text)

    async def add_device(self, device: dict[str, Any]) -> str:
        if any(existing["id"] == device["id"] for existing in self.spec["devices"]):
            raise HomeAssistantError(f"Simulated device {device['id']} exists")
        self.spec["devices"].append(device)
        await self.save()
        self.register_devices([device])
        for platform, (add_entities, factory) in self._platforms.items():
            entities = [
                factory(self, device, spec)
                for spec in device.get("entities", [])
                if spec["platform"] == platform
            ]
            if entities:
                add_entities(entities)
        return self.device_ids[device["id"]]

    async def remove_device(self, simulated_id: str) -> None:
        self.device(simulated_id)
        removed = {simulated_id} | {
            child["id"] for child in self.spec["devices"] if child.get("parent") == simulated_id
        }
        self.spec["devices"] = [d for d in self.spec["devices"] if d["id"] not in removed]
        await self.save()
        registry = dr.async_get(self.hass)
        for removed_id in removed:
            if (device_id := self.device_ids.pop(removed_id, None)) is not None:
                registry.async_remove_device(device_id)

    async def set_available(self, simulated_id: str, *, available: bool) -> None:
        self.device(simulated_id)["available"] = available
        await self.save()
        for entity in self.entities_of(simulated_id):
            entity.async_write_ha_state()


def _read(path: str) -> dict[str, Any]:
    try:
        return json.loads(Path(path).read_text(encoding="utf-8"))
    except FileNotFoundError:
        return {}


def _write(path: str, text: str) -> None:
    Path(path).write_text(text, encoding="utf-8")


async def async_setup(hass: HomeAssistant, config: ConfigType) -> bool:
    if DOMAIN in config and not hass.config_entries.async_entries(DOMAIN):
        hass.async_create_task(
            hass.config_entries.flow.async_init(
                DOMAIN, context={"source": SOURCE_IMPORT}, data={},
            ),
        )
    _register_services(hass)
    return True


async def async_setup_entry(hass: HomeAssistant, entry: SimulationConfigEntry) -> bool:
    spec = await hass.async_add_executor_job(_read, hass.config.path(SPEC_FILE))
    simulation = Simulation(hass, entry, spec)
    simulation.register_devices(simulation.spec["devices"])
    entry.runtime_data = simulation
    await hass.config_entries.async_forward_entry_setups(entry, PLATFORMS)
    return True


async def async_unload_entry(hass: HomeAssistant, entry: SimulationConfigEntry) -> bool:
    return await hass.config_entries.async_unload_platforms(entry, PLATFORMS)


def _simulation(hass: HomeAssistant) -> Simulation:
    entries = hass.config_entries.async_loaded_entries(DOMAIN)
    if not entries:
        raise HomeAssistantError("Simulated devices are not loaded")
    return entries[0].runtime_data


def _register_services(hass: HomeAssistant) -> None:
    async def report(call: ServiceCall) -> None:
        simulation = _simulation(hass)
        for entity_id in call.data["entity_id"]:
            simulation.entity(entity_id).report(dict(call.data["values"]))

    async def set_available(call: ServiceCall) -> None:
        await _simulation(hass).set_available(call.data["device"], available=call.data["available"])

    async def add_device(call: ServiceCall) -> dict[str, Any]:
        device_id = await _simulation(hass).add_device(dict(call.data["device"]))
        return {"device_id": device_id}

    async def remove_device(call: ServiceCall) -> None:
        await _simulation(hass).remove_device(call.data["device"])

    hass.services.async_register(
        DOMAIN,
        "report",
        report,
        schema=probatio.Schema(
            {
                probatio.Required("entity_id"): cv.entity_ids,
                probatio.Required("values"): dict,
            },
        ),
    )
    hass.services.async_register(
        DOMAIN,
        "set_available",
        set_available,
        schema=probatio.Schema(
            {
                probatio.Required("device"): str,
                probatio.Required("available"): bool,
            },
        ),
    )
    hass.services.async_register(
        DOMAIN,
        "add_device",
        add_device,
        schema=probatio.Schema({probatio.Required("device"): dict}),
        supports_response=SupportsResponse.OPTIONAL,
    )
    hass.services.async_register(
        DOMAIN,
        "remove_device",
        remove_device,
        schema=probatio.Schema({probatio.Required("device"): str}),
    )


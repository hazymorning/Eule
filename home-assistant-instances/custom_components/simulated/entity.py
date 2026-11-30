from __future__ import annotations

from typing import TYPE_CHECKING, Any

from homeassistant.const import EntityCategory
from homeassistant.helpers.device_registry import ChildDeviceInfo, DeviceInfo
from homeassistant.helpers.restore_state import RestoredExtraData, RestoreEntity

from .const import DOMAIN

if TYPE_CHECKING:
    from . import Simulation


class SimulatedEntity(RestoreEntity):
    """An entity whose state is a dict that commands and reports change."""

    _attr_should_poll = False
    _attr_has_entity_name = True

    def __init__(self, simulation: Simulation, device: dict[str, Any] | None, spec: dict[str, Any]) -> None:
        self.simulation = simulation
        self.device_spec = device
        self.spec = spec
        self.values: dict[str, Any] = dict(spec.get("state") or {})
        self.spec_options: dict[str, Any] = spec.get("options") or {}
        if device is None:
            self._attr_unique_id = spec["key"]
            self._attr_name = spec["name"]
        else:
            self._attr_unique_id = f"{device['id']}-{spec['key']}"
            self._attr_name = spec.get("name")
            identifiers = {(DOMAIN, device["id"])}
            if parent := device.get("parent"):
                self._attr_device_info = ChildDeviceInfo(
                    identifiers=identifiers, parent_device_id=simulation.device_ids[parent],
                )
            else:
                self._attr_device_info = DeviceInfo(identifiers=identifiers)
        if category := spec.get("category"):
            self._attr_entity_category = EntityCategory(category)
        if spec.get("enabled") is False:
            self._attr_entity_registry_enabled_default = False
        if spec.get("visible") is False:
            self._attr_entity_registry_visible_default = False
        if device_class := spec.get("device_class"):
            self._attr_device_class = device_class
        if icon := spec.get("icon"):
            self._attr_icon = icon

    @property
    def available(self) -> bool:
        if self.device_spec is not None and not self.device_spec.get("available", True):
            return False
        return self.spec.get("available", True)

    @property
    def extra_restore_state_data(self) -> RestoredExtraData:
        return RestoredExtraData(self.values)

    async def async_added_to_hass(self) -> None:
        await super().async_added_to_hass()
        if (restored := await self.async_get_last_extra_data()) is not None:
            self.values.update(restored.as_dict())
        self.simulation.track(self)

    async def async_will_remove_from_hass(self) -> None:
        self.simulation.untrack(self)
        await super().async_will_remove_from_hass()

    def apply(self, **values: Any) -> None:
        self.values.update(values)
        self.async_write_ha_state()

    def report(self, values: dict[str, Any]) -> None:
        """Take a change that happened on the device itself."""
        self.apply(**values)

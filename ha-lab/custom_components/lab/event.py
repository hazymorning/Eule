from __future__ import annotations

from typing import Any

from homeassistant.components.event import EventDeviceClass, EventEntity
from homeassistant.core import HomeAssistant

from .entity import LabEntity


async def async_setup_entry(hass: HomeAssistant, entry, async_add_entities) -> None:
    entry.runtime_data.add_platform("event", async_add_entities, LabEvent)


class LabEvent(LabEntity, EventEntity):
    def __init__(self, *args: Any) -> None:
        super().__init__(*args)
        if device_class := self.spec.get("device_class"):
            self._attr_device_class = EventDeviceClass(device_class)
        self._attr_event_types = self.lab_options["event_types"]

    def report(self, values: dict[str, Any]) -> None:
        self._trigger_event(values["event_type"])
        self.async_write_ha_state()

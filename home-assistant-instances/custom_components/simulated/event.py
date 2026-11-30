from __future__ import annotations

from typing import TYPE_CHECKING, Any

from homeassistant.components.event import EventDeviceClass, EventEntity

from .entity import SimulatedEntity

if TYPE_CHECKING:
    from homeassistant.core import HomeAssistant
    from homeassistant.helpers.entity_platform import AddConfigEntryEntitiesCallback

    from . import SimulationConfigEntry


async def async_setup_entry(
    hass: HomeAssistant,
    entry: SimulationConfigEntry,
    async_add_entities: AddConfigEntryEntitiesCallback,
) -> None:
    entry.runtime_data.add_platform("event", async_add_entities, SimulatedEvent)


class SimulatedEvent(SimulatedEntity, EventEntity):
    def __init__(self, *args: Any) -> None:
        super().__init__(*args)
        if device_class := self.spec.get("device_class"):
            self._attr_device_class = EventDeviceClass(device_class)
        self._attr_event_types = self.spec_options["event_types"]

    def report(self, values: dict[str, Any]) -> None:
        self._trigger_event(values["event_type"])
        self.async_write_ha_state()

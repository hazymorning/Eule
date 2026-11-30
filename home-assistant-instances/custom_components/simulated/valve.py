from __future__ import annotations

from typing import TYPE_CHECKING, Any

from homeassistant.components.valve import ValveDeviceClass, ValveEntity, ValveEntityFeature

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
    entry.runtime_data.add_platform("valve", async_add_entities, SimulatedValve)


class SimulatedValve(SimulatedEntity, ValveEntity):
    def __init__(self, *args: Any) -> None:
        super().__init__(*args)
        if device_class := self.spec.get("device_class"):
            self._attr_device_class = ValveDeviceClass(device_class)
        self._attr_reports_position = self.spec_options.get("position", False)
        features = ValveEntityFeature.OPEN | ValveEntityFeature.CLOSE
        if self._attr_reports_position:
            features |= ValveEntityFeature.SET_POSITION
        self._attr_supported_features = features

    @property
    def current_valve_position(self) -> int | None:
        return self.values.get("position", 0) if self._attr_reports_position else None

    @property
    def is_closed(self) -> bool:
        return self.values.get("position", 0) == 0

    async def async_open_valve(self) -> None:
        self.apply(position=100)

    async def async_close_valve(self) -> None:
        self.apply(position=0)

    async def async_set_valve_position(self, position: int) -> None:
        self.apply(position=position)

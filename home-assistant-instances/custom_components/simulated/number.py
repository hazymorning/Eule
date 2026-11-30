from __future__ import annotations

from typing import TYPE_CHECKING, Any

from homeassistant.components.number import NumberDeviceClass, NumberEntity, NumberMode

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
    entry.runtime_data.add_platform("number", async_add_entities, SimulatedNumber)


class SimulatedNumber(SimulatedEntity, NumberEntity):
    def __init__(self, *args: Any) -> None:
        super().__init__(*args)
        if device_class := self.spec.get("device_class"):
            self._attr_device_class = NumberDeviceClass(device_class)
        self._attr_native_min_value = self.spec_options.get("min", 0)
        self._attr_native_max_value = self.spec_options.get("max", 100)
        self._attr_native_step = self.spec_options.get("step", 1)
        self._attr_mode = NumberMode(self.spec_options.get("mode", "auto"))
        if unit := self.spec.get("unit"):
            self._attr_native_unit_of_measurement = unit

    @property
    def native_value(self) -> float | None:
        return self.values.get("value")

    async def async_set_native_value(self, value: float) -> None:
        self.apply(value=value)

from __future__ import annotations

from typing import Any

from homeassistant.components.sensor import SensorDeviceClass, SensorEntity, SensorStateClass
from homeassistant.core import HomeAssistant
from homeassistant.util import dt as dt_util

from .entity import SimulatedEntity


async def async_setup_entry(hass: HomeAssistant, entry, async_add_entities) -> None:
    entry.runtime_data.add_platform("sensor", async_add_entities, SimulatedSensor)


class SimulatedSensor(SimulatedEntity, SensorEntity):
    def __init__(self, *args: Any) -> None:
        super().__init__(*args)
        if device_class := self.spec.get("device_class"):
            self._attr_device_class = SensorDeviceClass(device_class)
        if unit := self.spec.get("unit"):
            self._attr_native_unit_of_measurement = unit
        if state_class := self.spec.get("state_class"):
            self._attr_state_class = SensorStateClass(state_class)
        if "precision" in self.spec_options:
            self._attr_suggested_display_precision = self.spec_options["precision"]
        if choices := self.spec_options.get("choices"):
            self._attr_options = choices

    @property
    def native_value(self):
        value = self.values.get("value")
        if self.device_class == SensorDeviceClass.TIMESTAMP and isinstance(value, str):
            return dt_util.parse_datetime(value)
        return value

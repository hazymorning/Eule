from __future__ import annotations

from typing import Any

from homeassistant.components.button import ButtonDeviceClass, ButtonEntity
from homeassistant.core import HomeAssistant

from .entity import SimulatedEntity


async def async_setup_entry(hass: HomeAssistant, entry, async_add_entities) -> None:
    entry.runtime_data.add_platform("button", async_add_entities, SimulatedButton)


class SimulatedButton(SimulatedEntity, ButtonEntity):
    def __init__(self, *args: Any) -> None:
        super().__init__(*args)
        if device_class := self.spec.get("device_class"):
            self._attr_device_class = ButtonDeviceClass(device_class)

    async def async_press(self) -> None:
        """Pressing changes nothing beyond the time Home Assistant records as state."""

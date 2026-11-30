from __future__ import annotations

from typing import TYPE_CHECKING, Any

from homeassistant.components.button import ButtonDeviceClass, ButtonEntity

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
    entry.runtime_data.add_platform("button", async_add_entities, SimulatedButton)


class SimulatedButton(SimulatedEntity, ButtonEntity):
    def __init__(self, *args: Any) -> None:
        super().__init__(*args)
        if device_class := self.spec.get("device_class"):
            self._attr_device_class = ButtonDeviceClass(device_class)

    async def async_press(self) -> None:
        """Pressing changes nothing beyond the time Home Assistant records as state."""

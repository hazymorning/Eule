from __future__ import annotations

from typing import TYPE_CHECKING, Any

from homeassistant.components.switch import SwitchDeviceClass, SwitchEntity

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
    entry.runtime_data.add_platform("switch", async_add_entities, SimulatedSwitch)


class SimulatedSwitch(SimulatedEntity, SwitchEntity):
    def __init__(self, *args: Any) -> None:
        super().__init__(*args)
        if device_class := self.spec.get("device_class"):
            self._attr_device_class = SwitchDeviceClass(device_class)

    @property
    def is_on(self) -> bool:
        return self.values.get("on", False)

    async def async_turn_on(self, **kwargs: Any) -> None:
        self.apply(on=True)

    async def async_turn_off(self, **kwargs: Any) -> None:
        self.apply(on=False)

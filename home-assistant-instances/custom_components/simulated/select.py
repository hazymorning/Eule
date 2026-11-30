from __future__ import annotations

from typing import Any

from homeassistant.components.select import SelectEntity
from homeassistant.core import HomeAssistant

from .entity import SimulatedEntity


async def async_setup_entry(hass: HomeAssistant, entry, async_add_entities) -> None:
    entry.runtime_data.add_platform("select", async_add_entities, SimulatedSelect)


class SimulatedSelect(SimulatedEntity, SelectEntity):
    def __init__(self, *args: Any) -> None:
        super().__init__(*args)
        self._attr_options = self.spec_options["choices"]

    @property
    def current_option(self) -> str | None:
        return self.values.get("option", self._attr_options[0])

    async def async_select_option(self, option: str) -> None:
        self.apply(option=option)

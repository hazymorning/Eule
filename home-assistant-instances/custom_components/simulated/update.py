from __future__ import annotations

from typing import Any

from homeassistant.components.update import UpdateEntity, UpdateEntityFeature
from homeassistant.core import HomeAssistant

from .entity import SimulatedEntity


async def async_setup_entry(hass: HomeAssistant, entry, async_add_entities) -> None:
    entry.runtime_data.add_platform("update", async_add_entities, SimulatedUpdate)


class SimulatedUpdate(SimulatedEntity, UpdateEntity):
    _attr_supported_features = UpdateEntityFeature.INSTALL

    def __init__(self, *args: Any) -> None:
        super().__init__(*args)
        self._attr_title = self.spec_options.get("title")
        self._attr_release_summary = self.spec_options.get("summary")

    @property
    def installed_version(self) -> str | None:
        return self.values.get("installed")

    @property
    def latest_version(self) -> str | None:
        return self.values.get("latest")

    async def async_install(self, version: str | None, backup: bool, **kwargs: Any) -> None:
        self.apply(installed=version or self.latest_version)

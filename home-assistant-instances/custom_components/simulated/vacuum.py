from __future__ import annotations

import asyncio
from typing import TYPE_CHECKING, Any

from homeassistant.components.vacuum import StateVacuumEntity, VacuumActivity, VacuumEntityFeature

from .entity import SimulatedEntity

if TYPE_CHECKING:
    from homeassistant.core import HomeAssistant
    from homeassistant.helpers.entity_platform import AddConfigEntryEntitiesCallback

    from . import SimulationConfigEntry

DOCKING_SECONDS = 5


async def async_setup_entry(
    hass: HomeAssistant,
    entry: SimulationConfigEntry,
    async_add_entities: AddConfigEntryEntitiesCallback,
) -> None:
    entry.runtime_data.add_platform("vacuum", async_add_entities, SimulatedVacuum)


class SimulatedVacuum(SimulatedEntity, StateVacuumEntity):
    def __init__(self, *args: Any) -> None:
        super().__init__(*args)
        features = (
            VacuumEntityFeature.STATE
            | VacuumEntityFeature.START
            | VacuumEntityFeature.STOP
            | VacuumEntityFeature.PAUSE
            | VacuumEntityFeature.RETURN_HOME
        )
        if fan_speeds := self.spec_options.get("fan_speeds"):
            features |= VacuumEntityFeature.FAN_SPEED
            self._attr_fan_speed_list = fan_speeds
        self._attr_supported_features = features

    @property
    def activity(self) -> VacuumActivity:
        return VacuumActivity(self.values.get("activity", VacuumActivity.DOCKED))

    @property
    def fan_speed(self) -> str | None:
        return self.values.get("fan_speed") if self.spec_options.get("fan_speeds") else None

    async def async_start(self) -> None:
        self.apply(activity=VacuumActivity.CLEANING.value)

    async def async_pause(self) -> None:
        self.apply(activity=VacuumActivity.PAUSED.value)

    async def async_stop(self, **kwargs: Any) -> None:
        self.apply(activity=VacuumActivity.IDLE.value)

    async def async_return_to_base(self, **kwargs: Any) -> None:
        self.apply(activity=VacuumActivity.RETURNING.value)
        self.hass.async_create_background_task(self._dock(), f"simulated vacuum {self.entity_id}")

    async def _dock(self) -> None:
        await asyncio.sleep(DOCKING_SECONDS)
        if self.activity == VacuumActivity.RETURNING:
            self.apply(activity=VacuumActivity.DOCKED.value)

    async def async_set_fan_speed(self, fan_speed: str, **kwargs: Any) -> None:
        self.apply(fan_speed=fan_speed)

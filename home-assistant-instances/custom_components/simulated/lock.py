from __future__ import annotations

import asyncio
from typing import TYPE_CHECKING, Any

from homeassistant.components.lock import LockEntity, LockEntityFeature, LockState

from .entity import SimulatedEntity

if TYPE_CHECKING:
    from homeassistant.core import HomeAssistant
    from homeassistant.helpers.entity_platform import AddConfigEntryEntitiesCallback

    from . import SimulationConfigEntry

SETTLED = {
    LockState.LOCKING: LockState.LOCKED,
    LockState.UNLOCKING: LockState.UNLOCKED,
    LockState.OPENING: LockState.OPEN,
}


async def async_setup_entry(
    hass: HomeAssistant,
    entry: SimulationConfigEntry,
    async_add_entities: AddConfigEntryEntitiesCallback,
) -> None:
    entry.runtime_data.add_platform("lock", async_add_entities, SimulatedLock)


class SimulatedLock(SimulatedEntity, LockEntity):
    """A lock that passes through locking, unlocking or opening for its delay."""

    def __init__(self, *args: Any) -> None:
        super().__init__(*args)
        if self.spec_options.get("open"):
            self._attr_supported_features = LockEntityFeature.OPEN
        self._delay = self.spec_options.get("delay", 1.5)

    @property
    def _state(self) -> str:
        return self.values.get("state", LockState.LOCKED)

    @property
    def is_locked(self) -> bool:
        return self._state == LockState.LOCKED

    @property
    def is_locking(self) -> bool:
        return self._state == LockState.LOCKING

    @property
    def is_unlocking(self) -> bool:
        return self._state == LockState.UNLOCKING

    @property
    def is_jammed(self) -> bool:
        return self._state == LockState.JAMMED

    @property
    def is_open(self) -> bool:
        return self._state == LockState.OPEN

    @property
    def is_opening(self) -> bool:
        return self._state == LockState.OPENING

    async def async_added_to_hass(self) -> None:
        await super().async_added_to_hass()
        if (settled := SETTLED.get(LockState(self._state))) is not None:
            self.values["state"] = settled.value

    def _pass(self, through: LockState) -> None:
        self.apply(state=through.value)
        self.hass.async_create_background_task(
            self._settle(SETTLED[through]), f"simulated lock {self.entity_id}",
        )

    async def _settle(self, to: LockState) -> None:
        await asyncio.sleep(self._delay)
        self.apply(state=to.value)

    async def async_lock(self, **kwargs: Any) -> None:
        self._pass(LockState.LOCKING)

    async def async_unlock(self, **kwargs: Any) -> None:
        self._pass(LockState.UNLOCKING)

    async def async_open(self, **kwargs: Any) -> None:
        self._pass(LockState.OPENING)

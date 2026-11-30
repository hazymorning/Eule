from __future__ import annotations

import asyncio
from typing import TYPE_CHECKING, Any

from homeassistant.components.cover import (
    ATTR_POSITION,
    CoverDeviceClass,
    CoverEntity,
    CoverEntityFeature,
)

from .entity import SimulatedEntity

if TYPE_CHECKING:
    from homeassistant.core import HomeAssistant
    from homeassistant.helpers.entity_platform import AddConfigEntryEntitiesCallback

    from . import SimulationConfigEntry

STEP = 5


async def async_setup_entry(
    hass: HomeAssistant,
    entry: SimulationConfigEntry,
    async_add_entities: AddConfigEntryEntitiesCallback,
) -> None:
    entry.runtime_data.add_platform("cover", async_add_entities, SimulatedCover)


class SimulatedCover(SimulatedEntity, CoverEntity):
    """A cover that travels in steps of five percent over its travel time."""

    def __init__(self, *args: Any) -> None:
        super().__init__(*args)
        if device_class := self.spec.get("device_class"):
            self._attr_device_class = CoverDeviceClass(device_class)
        self._positional = self.spec_options.get("position", True)
        features = CoverEntityFeature.OPEN | CoverEntityFeature.CLOSE | CoverEntityFeature.STOP
        if self._positional:
            features |= CoverEntityFeature.SET_POSITION
        self._attr_supported_features = features
        self._travel = self.spec_options.get("travel", 0)
        self._motion: asyncio.Task | None = None

    async def async_added_to_hass(self) -> None:
        await super().async_added_to_hass()
        self.values.pop("moving", None)

    async def async_will_remove_from_hass(self) -> None:
        if self._motion is not None:
            self._motion.cancel()
        await super().async_will_remove_from_hass()

    @property
    def current_cover_position(self) -> int | None:
        return self.values.get("position", 0) if self._positional else None

    @property
    def is_closed(self) -> bool:
        return self.values.get("position", 0) == 0

    @property
    def is_opening(self) -> bool:
        return self.values.get("moving") == "opening"

    @property
    def is_closing(self) -> bool:
        return self.values.get("moving") == "closing"

    async def async_open_cover(self, **kwargs: Any) -> None:
        self._move(100)

    async def async_close_cover(self, **kwargs: Any) -> None:
        self._move(0)

    async def async_set_cover_position(self, **kwargs: Any) -> None:
        self._move(kwargs[ATTR_POSITION])

    async def async_stop_cover(self, **kwargs: Any) -> None:
        if self._motion is not None:
            self._motion.cancel()
            self._motion = None
        self.apply(moving=None)

    def report(self, values: dict[str, Any]) -> None:
        if self._motion is not None:
            self._motion.cancel()
            self._motion = None
        super().report(values)

    def _move(self, target: int) -> None:
        if self._motion is not None:
            self._motion.cancel()
            self._motion = None
        start = self.values.get("position", 0)
        if target == start:
            self.apply(moving=None)
            return
        if not self._travel:
            self.apply(position=target, moving=None)
            return
        self.apply(moving="opening" if target > start else "closing")
        self._motion = self.hass.async_create_background_task(
            self._travel_to(start, target), f"simulated cover {self.entity_id}",
        )

    async def _travel_to(self, start: int, target: int) -> None:
        tick = self._travel * STEP / 100
        position = start
        while position != target:
            await asyncio.sleep(tick)
            position = min(target, position + STEP) if target > start else max(target, position - STEP)
            self.values["position"] = position
            self.async_write_ha_state()
        self._motion = None
        self.apply(moving=None)

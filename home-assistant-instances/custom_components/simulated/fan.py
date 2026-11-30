from __future__ import annotations

from typing import TYPE_CHECKING, Any

from homeassistant.components.fan import FanEntity, FanEntityFeature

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
    entry.runtime_data.add_platform("fan", async_add_entities, SimulatedFan)


class SimulatedFan(SimulatedEntity, FanEntity):
    def __init__(self, *args: Any) -> None:
        super().__init__(*args)
        features = FanEntityFeature.TURN_ON | FanEntityFeature.TURN_OFF
        if speed_count := self.spec_options.get("speed_count"):
            features |= FanEntityFeature.SET_SPEED
            self._attr_speed_count = speed_count
        if self.spec_options.get("oscillate"):
            features |= FanEntityFeature.OSCILLATE
        if presets := self.spec_options.get("presets"):
            features |= FanEntityFeature.PRESET_MODE
            self._attr_preset_modes = presets
        self._attr_supported_features = features

    @property
    def is_on(self) -> bool:
        return self.values.get("on", False)

    @property
    def percentage(self) -> int | None:
        if not self.spec_options.get("speed_count"):
            return None
        return self.values.get("percentage", 50) if self.is_on else 0

    @property
    def oscillating(self) -> bool | None:
        return self.values.get("oscillating", False) if self.spec_options.get("oscillate") else None

    @property
    def preset_mode(self) -> str | None:
        return self.values.get("preset_mode") if self.is_on else None

    async def async_turn_on(
        self, percentage: int | None = None, preset_mode: str | None = None, **kwargs: Any,
    ) -> None:
        values: dict[str, Any] = {"on": True}
        if percentage is not None:
            values["percentage"] = percentage
        if preset_mode is not None:
            values["preset_mode"] = preset_mode
        self.apply(**values)

    async def async_turn_off(self, **kwargs: Any) -> None:
        self.apply(on=False)

    async def async_set_percentage(self, percentage: int) -> None:
        if percentage == 0:
            self.apply(on=False)
        else:
            self.apply(on=True, percentage=percentage)

    async def async_set_preset_mode(self, preset_mode: str) -> None:
        self.apply(on=True, preset_mode=preset_mode)

    async def async_oscillate(self, oscillating: bool) -> None:
        self.apply(oscillating=oscillating)

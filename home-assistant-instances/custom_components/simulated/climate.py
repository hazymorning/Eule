from __future__ import annotations

from typing import TYPE_CHECKING, Any

from homeassistant.components.climate import (
    ATTR_HVAC_MODE,
    ClimateEntity,
    ClimateEntityFeature,
    HVACAction,
    HVACMode,
)
from homeassistant.const import ATTR_TEMPERATURE, UnitOfTemperature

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
    entry.runtime_data.add_platform("climate", async_add_entities, SimulatedClimate)


class SimulatedClimate(SimulatedEntity, ClimateEntity):
    _attr_native_temperature_unit = UnitOfTemperature.CELSIUS

    def __init__(self, *args: Any) -> None:
        super().__init__(*args)
        self._attr_hvac_modes = [
            HVACMode(mode) for mode in self.spec_options.get("hvac_modes", ["heat", "off"])
        ]
        self._attr_min_temp = self.spec_options.get("min_temp", 5)
        self._attr_max_temp = self.spec_options.get("max_temp", 30)
        self._attr_target_temperature_step = self.spec_options.get("step", 0.5)
        features = (
            ClimateEntityFeature.TARGET_TEMPERATURE
            | ClimateEntityFeature.TURN_ON
            | ClimateEntityFeature.TURN_OFF
        )
        if presets := self.spec_options.get("presets"):
            features |= ClimateEntityFeature.PRESET_MODE
            self._attr_preset_modes = presets
        self._attr_supported_features = features

    @property
    def hvac_mode(self) -> HVACMode:
        return HVACMode(self.values.get("hvac_mode", self._attr_hvac_modes[0]))

    @property
    def hvac_action(self) -> HVACAction:
        current = self.native_current_temperature
        target = self.native_target_temperature
        mode = self.hvac_mode
        if mode == HVACMode.OFF:
            return HVACAction.OFF
        if mode in (HVACMode.HEAT, HVACMode.AUTO, HVACMode.HEAT_COOL) and current < target - 0.2:
            return HVACAction.HEATING
        if mode in (HVACMode.COOL, HVACMode.AUTO, HVACMode.HEAT_COOL) and current > target + 0.2:
            return HVACAction.COOLING
        return HVACAction.IDLE

    @property
    def native_current_temperature(self) -> float:
        return self.values.get("current_temperature", 20.0)

    @property
    def native_target_temperature(self) -> float:
        return self.values.get("temperature", 21.0)

    @property
    def current_humidity(self) -> float | None:
        return self.values.get("current_humidity")

    @property
    def preset_mode(self) -> str | None:
        return self.values.get("preset_mode") if self.spec_options.get("presets") else None

    async def async_set_temperature(self, **kwargs: Any) -> None:
        values: dict[str, Any] = {}
        if (temperature := kwargs.get(ATTR_TEMPERATURE)) is not None:
            values["temperature"] = temperature
        if (mode := kwargs.get(ATTR_HVAC_MODE)) is not None:
            values["hvac_mode"] = HVACMode(mode).value
        self.apply(**values)

    async def async_set_hvac_mode(self, hvac_mode: HVACMode) -> None:
        self.apply(hvac_mode=HVACMode(hvac_mode).value)

    async def async_set_preset_mode(self, preset_mode: str) -> None:
        self.apply(preset_mode=preset_mode)

    async def async_turn_on(self) -> None:
        on_modes = [mode for mode in self._attr_hvac_modes if mode != HVACMode.OFF]
        self.apply(hvac_mode=self.values.get("last_on_mode", on_modes[0].value))

    async def async_turn_off(self) -> None:
        if self.hvac_mode != HVACMode.OFF:
            self.values["last_on_mode"] = self.hvac_mode.value
        self.apply(hvac_mode=HVACMode.OFF.value)

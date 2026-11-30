from __future__ import annotations

from typing import TYPE_CHECKING, Any

from homeassistant.components.light import (
    ATTR_BRIGHTNESS,
    ATTR_COLOR_TEMP_KELVIN,
    ATTR_EFFECT,
    ATTR_HS_COLOR,
    ATTR_RGB_COLOR,
    ATTR_XY_COLOR,
    ColorMode,
    LightEntity,
    LightEntityFeature,
)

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
    entry.runtime_data.add_platform("light", async_add_entities, SimulatedLight)


class SimulatedLight(SimulatedEntity, LightEntity):
    def __init__(self, *args: Any) -> None:
        super().__init__(*args)
        self._modes = [ColorMode(mode) for mode in self.spec_options.get("color_modes", ["onoff"])]
        self._attr_supported_color_modes = set(self._modes)
        self._attr_min_color_temp_kelvin = self.spec_options.get("min_kelvin", 2200)
        self._attr_max_color_temp_kelvin = self.spec_options.get("max_kelvin", 6500)
        if effects := self.spec_options.get("effects"):
            self._attr_effect_list = effects
            self._attr_supported_features = LightEntityFeature.EFFECT

    @property
    def is_on(self) -> bool:
        return self.values.get("on", False)

    @property
    def color_mode(self) -> ColorMode:
        mode = self.values.get("color_mode")
        if mode is not None and ColorMode(mode) in self._modes:
            return ColorMode(mode)
        return self._modes[0]

    @property
    def brightness(self) -> int | None:
        if self.color_mode == ColorMode.ONOFF:
            return None
        return self.values.get("brightness", 255)

    @property
    def color_temp_kelvin(self) -> int | None:
        return self.values.get("color_temp_kelvin", 2700)

    @property
    def hs_color(self) -> tuple[float, float] | None:
        value = self.values.get("hs_color")
        return tuple(value) if value else (30.0, 60.0)

    @property
    def xy_color(self) -> tuple[float, float] | None:
        value = self.values.get("xy_color")
        return tuple(value) if value else (0.5, 0.41)

    @property
    def rgb_color(self) -> tuple[int, int, int] | None:
        value = self.values.get("rgb_color")
        return tuple(value) if value else (255, 180, 110)

    @property
    def effect(self) -> str | None:
        return self.values.get("effect")

    async def async_turn_on(self, **kwargs: Any) -> None:
        values: dict[str, Any] = {"on": True}
        if ATTR_BRIGHTNESS in kwargs:
            values["brightness"] = kwargs[ATTR_BRIGHTNESS]
        for attribute, mode in (
            (ATTR_COLOR_TEMP_KELVIN, ColorMode.COLOR_TEMP),
            (ATTR_HS_COLOR, ColorMode.HS),
            (ATTR_XY_COLOR, ColorMode.XY),
            (ATTR_RGB_COLOR, ColorMode.RGB),
        ):
            if attribute in kwargs and mode in self._modes:
                value = kwargs[attribute]
                values[attribute] = list(value) if isinstance(value, tuple) else value
                values["color_mode"] = mode.value
        if ATTR_EFFECT in kwargs:
            values["effect"] = kwargs[ATTR_EFFECT]
        self.apply(**values)

    async def async_turn_off(self, **kwargs: Any) -> None:
        self.apply(on=False)

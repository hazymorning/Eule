from __future__ import annotations

import math
from datetime import datetime, timedelta
from typing import TYPE_CHECKING, Any

from homeassistant.components.weather import Forecast, WeatherEntity, WeatherEntityFeature
from homeassistant.const import UnitOfPrecipitationDepth, UnitOfPressure, UnitOfSpeed, UnitOfTemperature
from homeassistant.core import HomeAssistant, callback
from homeassistant.helpers.event import async_track_time_change
from homeassistant.util import dt as dt_util

from .entity import SimulatedEntity

if TYPE_CHECKING:
    from homeassistant.helpers.entity_platform import AddConfigEntryEntitiesCallback

    from . import SimulationConfigEntry

HOURS = 48
DAYLIGHT = range(7, 17)


async def async_setup_entry(
    hass: HomeAssistant,
    entry: SimulationConfigEntry,
    async_add_entities: AddConfigEntryEntitiesCallback,
) -> None:
    entry.runtime_data.add_platform("weather", async_add_entities, SimulatedWeather)


class SimulatedWeather(SimulatedEntity, WeatherEntity):
    """Current values from the state; forecasts from the daily table in the options.

    Hourly values follow a daily curve between each day's low (04:00) and high (16:00).
    """

    _attr_native_temperature_unit = UnitOfTemperature.CELSIUS
    _attr_native_pressure_unit = UnitOfPressure.HPA
    _attr_native_wind_speed_unit = UnitOfSpeed.KILOMETERS_PER_HOUR
    _attr_native_precipitation_unit = UnitOfPrecipitationDepth.MILLIMETERS
    _attr_supported_features = WeatherEntityFeature.FORECAST_DAILY | WeatherEntityFeature.FORECAST_HOURLY

    async def async_added_to_hass(self) -> None:
        await super().async_added_to_hass()

        @callback
        def push(_: datetime) -> None:
            self.hass.async_create_task(self.async_update_listeners(None))

        self.async_on_remove(async_track_time_change(self.hass, push, minute=0, second=1))

    @property
    def condition(self) -> str | None:
        return self.values.get("condition")

    @property
    def native_temperature(self) -> float | None:
        return self.values.get("temperature")

    @property
    def native_apparent_temperature(self) -> float | None:
        return self.values.get("apparent_temperature")

    @property
    def humidity(self) -> float | None:
        return self.values.get("humidity")

    @property
    def native_pressure(self) -> float | None:
        return self.values.get("pressure")

    @property
    def native_wind_speed(self) -> float | None:
        return self.values.get("wind_speed")

    @property
    def wind_bearing(self) -> float | None:
        return self.values.get("wind_bearing")

    @property
    def cloud_coverage(self) -> int | None:
        return self.values.get("cloud_coverage")

    @property
    def uv_index(self) -> float | None:
        return self.values.get("uv_index")

    def report(self, values: dict[str, Any]) -> None:
        super().report(values)
        self.hass.async_create_task(self.async_update_listeners(None))

    def _days(self) -> list[dict[str, Any]]:
        return self.spec_options.get("daily", [])

    async def async_forecast_daily(self) -> list[Forecast]:
        start = dt_util.start_of_local_day()
        return [
            Forecast(
                datetime=(start + timedelta(days=index)).isoformat(),
                condition=day["condition"],
                native_temperature=day["high"],
                native_templow=day["low"],
                native_precipitation=day.get("precipitation", 0),
                precipitation_probability=day.get("probability", 0),
                native_wind_speed=day.get("wind_speed"),
            )
            for index, day in enumerate(self._days())
        ]

    async def async_forecast_hourly(self) -> list[Forecast]:
        days = self._days()
        if not days:
            return []
        today = dt_util.start_of_local_day()
        hour = dt_util.now().replace(minute=0, second=0, microsecond=0)
        forecast = []
        for offset in range(HOURS):
            time = hour + timedelta(hours=offset)
            day = days[min((time.date() - today.date()).days, len(days) - 1)]
            rise = (1 - math.cos(2 * math.pi * (time.hour - 4) / 24)) / 2
            night = time.hour not in DAYLIGHT
            condition = day["condition"]
            if night and condition in ("sunny", "partlycloudy"):
                condition = "clear-night"
            forecast.append(
                Forecast(
                    datetime=time.isoformat(),
                    condition=condition,
                    native_temperature=round(day["low"] + (day["high"] - day["low"]) * rise, 1),
                    native_precipitation=round(day.get("precipitation", 0) / 24, 2),
                    precipitation_probability=day.get("probability", 0),
                    native_wind_speed=day.get("wind_speed"),
                ),
            )
        return forecast

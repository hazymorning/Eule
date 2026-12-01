package io.github.hazymorning.zuhause.haclient

import kotlinx.serialization.Serializable

/** The current weather of the weather [control] and its forecast. */
@Serializable
public data class Weather(
    public val control: ControlId,
    public val condition: WeatherCondition?,
    public val temperature: Double?,
    public val temperatureUnit: String?,
    public val daily: List<Forecast>,
    public val hourly: List<Forecast>,
)

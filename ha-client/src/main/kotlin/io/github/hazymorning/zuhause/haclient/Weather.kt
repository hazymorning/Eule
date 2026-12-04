package io.github.hazymorning.zuhause.haclient

import kotlinx.serialization.Serializable

/**
 * The current weather of the weather [control] and its forecast. [apparentTemperature] is in [temperatureUnit],
 * [humidity] in percent, the forecast's amounts of precipitation in [precipitationUnit].
 */
@Serializable
public data class Weather(
    public val control: ControlId,
    public val condition: WeatherCondition?,
    public val temperature: Double?,
    public val temperatureUnit: String?,
    public val daily: List<Forecast>,
    public val hourly: List<Forecast>,
    public val apparentTemperature: Double? = null,
    public val humidity: Double? = null,
    public val windSpeed: Double? = null,
    public val windSpeedUnit: String? = null,
    public val precipitationUnit: String? = null,
) {
    /** Today's low, from the daily forecast, which starts with today. */
    public val low: Double? get() = daily.firstOrNull()?.lowTemperature

    /** Today's high, from the daily forecast. */
    public val high: Double? get() = daily.firstOrNull()?.temperature
}

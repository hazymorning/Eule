package io.github.hazymorning.zuhause.haclient

import kotlinx.serialization.Serializable

/**
 * One step of a forecast, starting at [time] (epoch milliseconds): its [precipitationChance] in percent and its amount
 * of [precipitation] in the [Weather.precipitationUnit] of its weather.
 */
@Serializable
public data class Forecast(
    public val time: Long,
    public val condition: WeatherCondition?,
    public val temperature: Double?,
    public val lowTemperature: Double?,
    public val precipitationChance: Int?,
    public val precipitation: Double? = null,
)

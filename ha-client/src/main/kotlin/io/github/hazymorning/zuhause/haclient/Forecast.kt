package io.github.hazymorning.zuhause.haclient

import kotlinx.serialization.Serializable

/** One step of a forecast, starting at [time] (epoch milliseconds). */
@Serializable
public data class Forecast(
    public val time: Long,
    public val condition: WeatherCondition?,
    public val temperature: Double?,
    public val lowTemperature: Double?,
    public val precipitationChance: Int?,
)

package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@SerialName("weather/subscribe_forecast")
internal data class WeatherSubscribeForecastMessage(
    val id: Int,
    @SerialName("entity_id") val entityId: String,
    @SerialName("forecast_type") val forecastType: String,
) : ClientMessage

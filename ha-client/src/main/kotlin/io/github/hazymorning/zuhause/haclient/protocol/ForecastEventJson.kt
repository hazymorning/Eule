package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.Serializable

/** The event of a `weather/subscribe_forecast` subscription. */
@Serializable
internal data class ForecastEventJson(val type: String, val forecast: List<ForecastJson>? = null)

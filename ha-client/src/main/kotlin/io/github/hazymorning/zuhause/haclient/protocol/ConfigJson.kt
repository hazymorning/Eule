package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class ConfigJson(
    @SerialName("location_name") val locationName: String = "",
    val language: String = "",
    @SerialName("time_zone") val timeZone: String = "",
    val state: String = "",
    val components: List<String> = emptyList(),
)

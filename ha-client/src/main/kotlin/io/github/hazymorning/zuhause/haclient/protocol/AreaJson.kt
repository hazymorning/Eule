package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class AreaJson(
    @SerialName("area_id") val areaId: String,
    val name: String,
    @SerialName("floor_id") val floorId: String? = null,
    val aliases: List<String> = emptyList(),
    val icon: String? = null,
    val picture: String? = null,
    @SerialName("temperature_entity_id") val temperatureEntityId: String? = null,
    @SerialName("humidity_entity_id") val humidityEntityId: String? = null,
    @SerialName("created_at") val createdAt: Double = 0.0,
)

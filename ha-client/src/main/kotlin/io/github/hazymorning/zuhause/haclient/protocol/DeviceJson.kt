package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class DeviceJson(
    val id: String,
    val name: String? = null,
    @SerialName("name_by_user") val nameByUser: String? = null,
    @SerialName("area_id") val areaId: String? = null,
    @SerialName("disabled_by") val disabledBy: String? = null,
    @SerialName("parent_device_id") val parentDeviceId: String? = null,
    @SerialName("next_name_part") val nextNamePart: String? = null,
    val model: String? = null,
    val manufacturer: String? = null,
    val identifiers: List<List<String>> = emptyList(),
    val connections: List<List<String>> = emptyList(),
)

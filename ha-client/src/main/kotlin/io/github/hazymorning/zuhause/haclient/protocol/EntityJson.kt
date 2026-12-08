package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
internal data class EntityJson(
    @SerialName("entity_id") val entityId: String,
    @SerialName("device_id") val deviceId: String? = null,
    @SerialName("area_id") val areaId: String? = null,
    @SerialName("entity_category") val entityCategory: String? = null,
    @SerialName("hidden_by") val hiddenBy: String? = null,
    @SerialName("disabled_by") val disabledBy: String? = null,
    val platform: String = "",
    val name: String? = null,
    @SerialName("original_name") val originalName: String? = null,
    @SerialName("next_name_part") val nextNamePart: String? = null,
    val options: JsonObject = JsonObject(emptyMap()),
    @SerialName("unique_id") val uniqueId: String? = null,
)

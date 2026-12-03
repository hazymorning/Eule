package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * Sets the picture of the area [areaId]: a path the server serves, or JSON null to take it away. It is a JSON element,
 * not a nullable string, because the protocol leaves nulls out and the server must see this one. Administrators only.
 */
@Serializable
@SerialName("config/area_registry/update")
internal data class AreaRegistryUpdateMessage(
    val id: Int,
    @SerialName("area_id") val areaId: String,
    val picture: JsonElement,
) : ClientMessage

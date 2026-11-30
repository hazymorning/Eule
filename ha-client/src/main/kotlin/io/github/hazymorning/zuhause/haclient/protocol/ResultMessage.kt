package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
@SerialName("result")
internal data class ResultMessage(
    val id: Int,
    val success: Boolean,
    val result: JsonElement? = null,
    val error: ErrorJson? = null,
) : ServerMessage

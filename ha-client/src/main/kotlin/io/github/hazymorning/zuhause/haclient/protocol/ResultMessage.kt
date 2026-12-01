package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
internal data class ResultMessage(
    val id: Int,
    val success: Boolean,
    val result: JsonElement? = null,
    val error: ErrorJson? = null,
) : ServerMessage

package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/** Keeps [value] under [key] for every user; only an administrator may. */
@Serializable
@SerialName("frontend/set_system_data")
internal data class SetSystemDataMessage(val id: Int, val key: String, val value: JsonElement) : ClientMessage

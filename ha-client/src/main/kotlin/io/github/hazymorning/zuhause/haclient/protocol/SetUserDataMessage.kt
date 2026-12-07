package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/** Keeps [value] under [key] for the user signed in alone; every user may. */
@Serializable
@SerialName("frontend/set_user_data")
internal data class SetUserDataMessage(val id: Int, val key: String, val value: JsonElement) : ClientMessage

package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** What the frontend keeps under [key] for the user signed in alone: now and on each change ([KeptValueJson]). */
@Serializable
@SerialName("frontend/subscribe_user_data")
internal data class SubscribeUserDataMessage(val id: Int, val key: String) : ClientMessage

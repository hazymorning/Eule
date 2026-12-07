package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** What the frontend keeps under [key] for every user: now and on each change ([SystemDataJson]). */
@Serializable
@SerialName("frontend/subscribe_system_data")
internal data class SubscribeSystemDataMessage(val id: Int, val key: String) : ClientMessage

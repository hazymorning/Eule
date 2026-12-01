package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@SerialName("subscribe_events")
internal data class SubscribeEventsMessage(val id: Int, @SerialName("event_type") val eventType: String) : ClientMessage

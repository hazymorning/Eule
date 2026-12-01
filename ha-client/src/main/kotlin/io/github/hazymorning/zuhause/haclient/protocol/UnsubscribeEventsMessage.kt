package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@SerialName("unsubscribe_events")
internal data class UnsubscribeEventsMessage(val id: Int, val subscription: Int) : ClientMessage

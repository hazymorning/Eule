package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/** The event of a `subscribe_events` subscription. */
@Serializable
internal data class EventJson(
    @SerialName("event_type") val eventType: String,
    val data: JsonObject = JsonObject(emptyMap()),
)

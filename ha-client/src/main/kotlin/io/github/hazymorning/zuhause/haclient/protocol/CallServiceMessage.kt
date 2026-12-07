package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/** Calls [service] of [domain]; [target] is null for a service that acts on no entity. */
@Serializable
@SerialName("call_service")
internal data class CallServiceMessage(
    val id: Int,
    val domain: String,
    val service: String,
    @SerialName("service_data") val serviceData: JsonObject,
    val target: TargetJson? = null,
) : ClientMessage

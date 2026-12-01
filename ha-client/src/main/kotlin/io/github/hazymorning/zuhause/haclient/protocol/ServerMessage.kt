package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject

internal sealed interface ServerMessage

internal val protocolJson =
    Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

/**
 * The messages in one frame. With `coalesce_messages` the server may send several as a JSON array.
 * Types this client does not use, such as `pong`, are left out.
 */
internal fun decodeFrame(text: String): List<ServerMessage> {
    val element = protocolJson.parseToJsonElement(text)
    val messages = if (element is JsonArray) element.map { it.jsonObject } else listOf(element.jsonObject)
    return messages.mapNotNull { it.toMessage() }
}

private fun JsonObject.toMessage(): ServerMessage? =
    when ((get("type") as? JsonPrimitive)?.content) {
        "auth_required" -> AuthRequiredMessage
        "auth_ok" -> AuthOkMessage
        "auth_invalid" -> protocolJson.decodeFromJsonElement<AuthInvalidMessage>(this)
        "result" -> protocolJson.decodeFromJsonElement<ResultMessage>(this)
        "event" -> protocolJson.decodeFromJsonElement<EventMessage>(this)
        else -> null
    }

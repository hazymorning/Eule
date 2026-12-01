package io.github.hazymorning.zuhause.haclient

import io.github.hazymorning.zuhause.haclient.protocol.AuthOkMessage
import io.github.hazymorning.zuhause.haclient.protocol.GetConfigMessage
import io.github.hazymorning.zuhause.haclient.protocol.NetworkUrlJson
import io.github.hazymorning.zuhause.haclient.protocol.NetworkUrlMessage
import io.github.hazymorning.zuhause.haclient.protocol.ResultMessage
import io.github.hazymorning.zuhause.haclient.protocol.protocolJson
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import java.io.IOException
import kotlin.time.Duration

/** What the server says about itself on the first socket after the code exchange. */
internal data class FirstAnswers(val config: JsonObject, val urls: NetworkUrlJson?)

/** Signs this socket in with [accessToken] and asks for the config and the addresses; null when that fails. */
internal suspend fun Socket.firstAnswers(accessToken: String, timeout: Duration): FirstAnswers? =
    try {
        withTimeoutOrNull(timeout) {
            authenticate(accessToken)
            val isSignedIn = receive().firstOrNull() == AuthOkMessage
            if (isSignedIn) ask() else null
        }
    } catch (_: IOException) {
        null
    } catch (_: IllegalArgumentException) {
        null // not a frame of Home Assistant's; SerializationException is one too
    }

private suspend fun Socket.ask(): FirstAnswers? {
    val configId = send { GetConfigMessage(it) }
    val urlsId = send { NetworkUrlMessage(it) }
    val results = mutableMapOf<Int, ResultMessage>()
    while (configId !in results || urlsId !in results) {
        receive().filterIsInstance<ResultMessage>().forEach { results[it.id] = it }
    }
    val config = results.getValue(configId).takeIf { it.success }?.result as? JsonObject
    val urls = results.getValue(urlsId).takeIf { it.success }?.result
    val decoded = urls?.let { protocolJson.decodeFromJsonElement<NetworkUrlJson>(it) }
    return config?.let { FirstAnswers(it, decoded) }
}

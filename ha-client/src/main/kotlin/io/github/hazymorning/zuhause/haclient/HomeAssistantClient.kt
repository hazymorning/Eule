package io.github.hazymorning.zuhause.haclient

import io.github.hazymorning.zuhause.haclient.protocol.AuthInvalidMessage
import io.github.hazymorning.zuhause.haclient.protocol.AuthMessage
import io.github.hazymorning.zuhause.haclient.protocol.AuthOkMessage
import io.github.hazymorning.zuhause.haclient.protocol.AuthRequiredMessage
import io.github.hazymorning.zuhause.haclient.protocol.ClientMessage
import io.github.hazymorning.zuhause.haclient.protocol.ConfigJson
import io.github.hazymorning.zuhause.haclient.protocol.GetConfigMessage
import io.github.hazymorning.zuhause.haclient.protocol.ResultMessage
import io.github.hazymorning.zuhause.haclient.protocol.ServerMessage
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.WebSocket

/** Talks to the server over its WebSocket API. The address is like `http://homeassistant.local:8123`. */
public class HomeAssistantClient(address: String, private val accessToken: String) {
    private val request = Request.Builder().url("${address.trimEnd('/')}/api/websocket").build()
    private val okHttpClient = OkHttpClient()
    private val json = Json { ignoreUnknownKeys = true }

    /** Signs in and reads the home. Throws when the server cannot be reached or rejects the access token. */
    public suspend fun fetchHome(): Home {
        val frames = Channel<String>(Channel.UNLIMITED)
        val webSocket = okHttpClient.newWebSocket(request, FrameListener(frames))
        try {
            val greeting = frames.receiveMessage()
            check(greeting == AuthRequiredMessage) { "Expected auth_required, got $greeting" }
            webSocket.sendMessage(AuthMessage(accessToken))
            val reply = frames.receiveMessage()
            if (reply is AuthInvalidMessage) error("The server rejected the access token: ${reply.message}")
            check(reply == AuthOkMessage) { "Expected auth_ok, got $reply" }
            webSocket.sendMessage(GetConfigMessage(GET_CONFIG_ID))
            return frames.receiveResult<ConfigJson>(GET_CONFIG_ID).toHome()
        } finally {
            webSocket.close(NORMAL_CLOSURE, null)
        }
    }

    private suspend fun ReceiveChannel<String>.receiveMessage(): ServerMessage =
        json.decodeFromString<ServerMessage>(receive())

    private suspend inline fun <reified T> ReceiveChannel<String>.receiveResult(id: Int): T {
        val reply = receiveMessage()
        check(reply is ResultMessage && reply.id == id) { "Expected the result of command $id, got $reply" }
        check(reply.success && reply.result != null) { "Command $id failed: $reply" }
        return json.decodeFromJsonElement(reply.result)
    }

    private fun WebSocket.sendMessage(message: ClientMessage) {
        check(send(json.encodeToString<ClientMessage>(message))) { "The WebSocket is closed" }
    }
}

private const val GET_CONFIG_ID = 1

private const val NORMAL_CLOSURE = 1000

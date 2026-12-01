package io.github.hazymorning.zuhause.haclient

import io.github.hazymorning.zuhause.haclient.protocol.AuthMessage
import io.github.hazymorning.zuhause.haclient.protocol.AuthRequiredMessage
import io.github.hazymorning.zuhause.haclient.protocol.ClientMessage
import io.github.hazymorning.zuhause.haclient.protocol.ServerMessage
import io.github.hazymorning.zuhause.haclient.protocol.decodeFrame
import io.github.hazymorning.zuhause.haclient.protocol.protocolJson
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.WebSocket
import java.io.IOException
import kotlin.time.Duration

/** One WebSocket to the server. Message ids count up from 1 per socket. */
internal class Socket private constructor(private val webSocket: WebSocket, val frames: ReceiveChannel<String>) {
    private var lastId = 0

    /** Sends the message [build] makes with the next id, and returns that id. */
    fun send(build: (id: Int) -> ClientMessage): Int {
        val id = nextId()
        write(build(id))
        return id
    }

    /** Takes the next id without sending; [send] it later, or leave a gap, which the server accepts. */
    fun nextId(): Int = ++lastId

    fun send(message: ClientMessage) = write(message)

    fun authenticate(accessToken: String) = write(AuthMessage(accessToken))

    suspend fun receive(): List<ServerMessage> = decodeFrame(frames.receive())

    /**
     * Ends the socket with code 1000. The server's answer is awaited for the route's timeout at most (OkHttp's
     * close timeout, set in `routed`); a socket that has already failed is torn down at once.
     */
    fun close() {
        if (!webSocket.close(NORMAL_CLOSURE, null)) webSocket.cancel()
    }

    private fun write(message: ClientMessage) {
        if (!webSocket.send(
                protocolJson.encodeToString<ClientMessage>(message),
            )
        ) {
            throw IOException("The WebSocket is closed")
        }
    }

    companion object {
        /** A socket to [address] that has answered with `auth_required`, or null when none answers in [timeout]. */
        suspend fun open(client: OkHttpClient, address: Address, timeout: Duration): Socket? {
            val frames = Channel<String>(Channel.UNLIMITED)
            val request = Request.Builder().url("${address.origin}/api/websocket").build()
            val socket = Socket(client.newWebSocket(request, FrameListener(frames)), frames)
            val answer =
                withTimeoutOrNull(timeout) {
                    try {
                        socket.receive()
                    } catch (_: IOException) {
                        null
                    } catch (_: IllegalArgumentException) {
                        null // a first frame that is not Home Assistant's; SerializationException is one too
                    }
                }
            if (answer?.firstOrNull() == AuthRequiredMessage) return socket
            socket.close()
            return null
        }
    }
}

internal const val NORMAL_CLOSURE = 1000

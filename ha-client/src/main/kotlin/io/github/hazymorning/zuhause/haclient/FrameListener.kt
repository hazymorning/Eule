package io.github.hazymorning.zuhause.haclient

import kotlinx.coroutines.channels.SendChannel
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.io.IOException

internal class FrameListener(private val frames: SendChannel<String>) : WebSocketListener() {
    override fun onMessage(webSocket: WebSocket, text: String) {
        frames.trySend(text)
    }

    override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
        webSocket.close(NORMAL_CLOSURE, null)
        frames.close(IOException("The server closed the WebSocket: $code $reason"))
    }

    override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
        frames.close(t)
    }
}

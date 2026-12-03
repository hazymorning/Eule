package io.github.hazymorning.zuhause.haclient

import io.github.hazymorning.zuhause.haclient.protocol.ClientMessage
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonElement
import java.io.IOException
import kotlin.time.Duration.Companion.seconds

/**
 * Asks the server a question on the socket in use, on the lane of its pass: the answer, or null without a socket, on a
 * refusal, when the socket closes or after a while.
 */
internal suspend fun ConnectionLoop.ask(build: (Int) -> ClientMessage): JsonElement? {
    val pass = serving
    return pass?.let {
        withTimeoutOrNull(ANSWER_WAIT) {
            withContext(serial) {
                try {
                    pass.request(build)
                } catch (_: IOException) {
                    null
                }
            }
        }
    }
}

private val ANSWER_WAIT = 15.seconds

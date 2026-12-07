package io.github.hazymorning.zuhause.haclient

import io.github.hazymorning.zuhause.haclient.protocol.ClientMessage
import io.github.hazymorning.zuhause.haclient.protocol.ResultMessage
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonElement
import kotlin.time.Duration.Companion.seconds

/**
 * Asks the server a question on the socket in use, on the lane of its pass: the answer, or null without a socket, on a
 * refusal, when the socket closes or after a while.
 */
internal suspend fun ConnectionLoop.ask(build: (Int) -> ClientMessage): JsonElement? =
    answer(build)?.takeIf { it.success }?.result

/** Asks the server to do what [build] says on the socket in use, as [ask] does: true once it has. */
internal suspend fun ConnectionLoop.tell(build: (Int) -> ClientMessage): Boolean = answer(build)?.success == true

private suspend fun ConnectionLoop.answer(build: (Int) -> ClientMessage): ResultMessage? {
    val pass = serving.value ?: return null
    return withTimeoutOrNull(ANSWER_WAIT) { withContext(serial) { pass.result(build) } }
}

private val ANSWER_WAIT = 15.seconds

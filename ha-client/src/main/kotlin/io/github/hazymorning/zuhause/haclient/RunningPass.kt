package io.github.hazymorning.zuhause.haclient

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.select

/** A [ConnectionPass] serving its socket on [candidate], running as a job of the loop. */
internal class RunningPass private constructor(
    val candidate: AddressCandidate,
    private val socket: Socket,
    val pass: ConnectionPass,
    private val job: Job,
) {
    suspend fun join() = job.join()

    /** True once the pass has loaded the home; false when it ended before. */
    suspend fun hasLoaded(): Boolean =
        select {
            pass.loaded.onAwait { true }
            job.onJoin { false }
        }

    /** Stops the pass and closes its socket; a command written on it and not answered is lost. */
    fun end(state: ClientState) {
        job.cancel()
        socket.close()
        state.update(HomeInput.ConnectionLost)
    }

    companion object {
        /** Starts serving [socket] in [scope], which carries the pass's one-thread lane. */
        fun start(
            scope: CoroutineScope,
            state: ClientState,
            candidate: AddressCandidate,
            socket: Socket,
            isWriting: Boolean,
        ): RunningPass {
            val pass = ConnectionPass(socket, state, isWriting)
            val job = scope.launch { serve(pass) }
            return RunningPass(candidate = candidate, socket = socket, pass = pass, job = job)
        }

        // The one boundary that catches: I/O and server data fail by nature, and a failure ends the pass like a
        // close. Nothing escapes the loop.
        @Suppress("TooGenericExceptionCaught")
        private suspend fun serve(pass: ConnectionPass) {
            try {
                pass.serve()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                // An ordinary close: the loop reconnects.
            }
        }
    }
}

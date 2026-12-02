package io.github.hazymorning.zuhause.design.control

import io.github.hazymorning.zuhause.design.Timing
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Sends the latest value at once and then at most once per interval while it changes; stopped, it sends no more. */
internal class Previews(private val scope: CoroutineScope) {
    private var job: Job? = null
    private var next: (() -> Unit)? = null

    fun <T> offer(value: T, send: (T) -> Unit) {
        next = { send(value) }
        if (job?.isActive == true) return
        job =
            scope.launch {
                var sending = next
                while (sending != null) {
                    next = null
                    sending()
                    delay(Timing.brightnessInterval)
                    sending = next
                }
            }
    }

    fun stop() {
        job?.cancel()
        job = null
        next = null
    }
}

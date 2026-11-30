package proto

import androidx.compose.runtime.AbstractApplier
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composition
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.snapshots.Snapshot
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield

object UnitApplier : AbstractApplier<Unit>(Unit) {
    override fun insertTopDown(index: Int, instance: Unit) = Unit
    override fun insertBottomUp(index: Int, instance: Unit) = Unit
    override fun remove(index: Int, count: Int) = Unit
    override fun move(from: Int, to: Int, count: Int) = Unit
    override fun onClear() = Unit
}

/**
 * The bare Compose runtime driving a composition with no UI, on its own "ui" thread, with
 * frames sent by hand. It plays the part Compose UI plays on Android (Recomposer, frame clock,
 * GlobalSnapshotManager), so recompositions can be counted on the JVM.
 */
class Harness(content: @Composable () -> Unit) : AutoCloseable {
    private val executor = Executors.newSingleThreadExecutor { Thread(it, "ui") }
    val ui = executor.asCoroutineDispatcher()
    private val clock = BroadcastFrameClock()
    private val scope = CoroutineScope(ui + clock + SupervisorJob())
    private val recomposer = Recomposer(scope.coroutineContext)
    private val composition = Composition(UnitApplier, recomposer)
    private val writes = Snapshot.registerGlobalWriteObserver {
        scope.launch { Snapshot.sendApplyNotifications() }
    }

    init {
        scope.launch { recomposer.runRecomposeAndApplyChanges() }
        runBlocking(ui) { composition.setContent(content) }
        drain()
    }

    /** Sends frames until the recomposer has nothing left to do. Returns the nanoseconds spent. */
    fun drain(): Long = runBlocking(ui) {
        val started = System.nanoTime()
        var idleRounds = 0
        while (idleRounds < 3) {
            yield()
            if (clock.hasAwaiters) {
                clock.sendFrame(System.nanoTime())
                idleRounds = 0
            } else if (recomposer.currentState.value == Recomposer.State.Idle) {
                idleRounds++
            }
        }
        System.nanoTime() - started
    }

    override fun close() {
        writes.dispose()
        composition.dispose()
        recomposer.cancel()
        scope.cancel()
        executor.shutdown()
    }
}

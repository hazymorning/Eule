package io.github.hazymorning.zuhause.design.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner

/**
 * A pull down that closes a page, told to the screens as the phone's back gesture is: while the finger pulls, the
 * screen beneath shows and the page goes down its share of the way ([move]), and once it lets go the page goes back
 * ([complete]) or stays ([cancel]). It comes from no edge of the screen ([NavigationEvent.EDGE_NONE]), which is how the
 * screens tell it from the back gesture, which fades the page away instead.
 */
internal class PullBack(private val input: DirectNavigationEventInput) {
    /** Whether something lies beneath the page for a pull to go back to. */
    val canGoBack: Boolean get() = input.hasEnabledBackHandlers

    /** True from a pull's [start] until it is let go, completed or cancelled. */
    var isGoing: Boolean = false
        private set

    fun start() {
        if (isGoing) return
        isGoing = true
        input.backStarted(NavigationEvent(swipeEdge = NavigationEvent.EDGE_NONE))
    }

    /** The page has gone [share] of its height down, from 0 to 1. */
    fun move(share: Float) {
        if (isGoing) input.backProgressed(NavigationEvent(swipeEdge = NavigationEvent.EDGE_NONE, progress = share))
    }

    fun complete() {
        if (!isGoing) return
        isGoing = false
        input.backCompleted()
    }

    fun cancel() {
        if (!isGoing) return
        isGoing = false
        input.backCancelled()
    }
}

/**
 * The [PullBack] of a page, while the screens around it take back gestures, null where none do; a pull still going
 * when the page leaves is cancelled.
 */
@Composable
internal fun rememberPullBack(): PullBack? {
    val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher ?: return null
    val input = remember(dispatcher) { DirectNavigationEventInput() }
    val back = remember(input) { PullBack(input) }
    DisposableEffect(dispatcher, input) {
        dispatcher.addInput(input)
        onDispose {
            back.cancel()
            dispatcher.removeInput(input)
        }
    }
    return back
}

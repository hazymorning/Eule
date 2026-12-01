package io.github.hazymorning.zuhause.room

import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.navigation3.runtime.NavKey
import io.github.hazymorning.zuhause.RoomKey
import io.github.hazymorning.zuhause.haclient.RoomId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * The room transitions of one back stack (room transition decision 5.1): a progress per room on screen, and where each
 * room card is, so that a room grows from its card and returns to it. Its scope is a composition's, so "Remove
 * animations" makes every transition a cut. A room that finishes opening is [onOpened].
 */
@Stable
class RoomTransitions(
    private val scope: CoroutineScope,
    private val backStack: MutableList<NavKey>,
    private val onOpened: (RoomId) -> Unit,
) {
    private val states = mutableStateMapOf<RoomId, RoomTransitionState>()
    private val cards = HashMap<RoomId, LayoutCoordinates>()

    /** Rooms on a restored back stack rest open; cleared after the first frame. */
    var isRestoring: Boolean = true

    /** The largest progress of the rooms present. */
    val coverProgress: Float get() = states.values.maxOfOrNull { it.progress } ?: 0f

    /** Some room rests open over the whole window: the scene beneath is hidden. */
    val coversScreen: Boolean get() = states.values.any { it.progress == 1f }

    /** Opens [room] from its card, or turns it back while it closes. There is one room level: it replaces a room. */
    fun open(room: RoomId) {
        val state = stateOf(room)
        scope.launch {
            state.open()
            onOpened(room)
        }
        if (backStack.lastOrNull() is RoomKey) {
            backStack[backStack.lastIndex] = RoomKey(room)
        } else {
            backStack += RoomKey(room)
        }
    }

    fun stateOf(room: RoomId): RoomTransitionState =
        states.getOrPut(room) { RoomTransitionState(initial = if (isRestoring) 1f else 0f) }

    fun progressOf(room: RoomId): Float = states[room]?.progress ?: 0f

    /** The room has closed and left the back stack. */
    fun forget(room: RoomId) {
        states.remove(room)
    }

    fun place(room: RoomId, card: LayoutCoordinates) {
        cards[room] = card
    }

    /** The card of [room], while it is on screen. */
    fun cardOf(room: RoomId): LayoutCoordinates? = cards[room]?.takeIf { it.isAttached }
}

/** The one [RoomTransitions] of the back stack; the value never changes. */
val LocalRoomTransitions = staticCompositionLocalOf<RoomTransitions?> { null }

package io.github.hazymorning.zuhause.room

import androidx.compose.foundation.shape.GenericShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.component.roomFallbackBounds
import io.github.hazymorning.zuhause.design.component.roomOutline
import io.github.hazymorning.zuhause.haclient.RoomId

// The outline lies between the card's bounds and the window; without a card on screen, it grows from the window's
// inset and fades in.
@Composable
internal fun Modifier.roomOutline(room: RoomId, state: RoomTransitionState, transitions: RoomTransitions): Modifier {
    val radius = with(LocalDensity.current) { Radii.roomCard.toPx() }
    val placed = remember { mutableStateOf<LayoutCoordinates?>(null) }
    return onPlaced { placed.value = it }.graphicsLayer {
        val progress = state.progress
        val window = Rect(Offset.Zero, size)
        val card = transitions.cardOf(room)
        val own = placed.value?.takeIf { it.isAttached }
        val from = if (card != null && own != null) own.localBoundingBoxOf(card, clipBounds = false) else null
        val outline =
            roomOutline(
                card = from ?: roomFallbackBounds(window),
                window = window,
                cardRadius = radius,
                progress = progress,
            )
        shape = GenericShape { _, _ -> addRoundRect(outline) }
        clip = true
        alpha = if (from == null) Motion.roomFallbackFade.valueAt(progress) else 1f
    }
}

// While the room opens, its controls take no touch until its content shows; while it closes, a touch on it turns it
// back.
internal fun Modifier.roomOutlineInput(state: RoomTransitionState, onReopen: () -> Unit): Modifier =
    pointerInput(state) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val isClosing = !state.isOpen
                if (isClosing && event.type == PointerEventType.Press) onReopen()
                if (isClosing || state.contentAlpha < Motion.roomInputAlpha) event.changes.forEach { it.consume() }
            }
        }
    }

/** The room's content (its top bar, header and cards) fades in and rises as the room opens. */
@Composable
fun Modifier.roomContent(): Modifier {
    val state = LocalRoomTransitionState.current ?: return this
    val rise = with(LocalDensity.current) { Motion.roomContentRise.toPx() }
    return graphicsLayer {
        alpha = state.contentAlpha
        translationY = rise * (1f - alpha)
    }
}

/** A room card or tile: the room grows from where it is, and it is hidden while its room is on screen. */
@Composable
fun Modifier.roomCard(room: RoomId): Modifier {
    val transitions = LocalRoomTransitions.current ?: return this
    return onPlaced { transitions.place(room, it) }
        .graphicsLayer { alpha = if (transitions.progressOf(room) > 0f) 0f else 1f }
}

/** The scene beneath a room recedes as the room opens, and is hidden while a room covers it. */
@Composable
fun Modifier.coveredByRoom(): Modifier {
    val transitions = LocalRoomTransitions.current ?: return this
    return graphicsLayer {
        val scale = 1f - (1f - Motion.homeRecede) * transitions.coverProgress
        scaleX = scale
        scaleY = scale
        alpha = if (transitions.coversScreen) 0f else 1f
    }
}

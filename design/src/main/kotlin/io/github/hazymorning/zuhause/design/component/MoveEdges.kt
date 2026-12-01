package io.github.hazymorning.zuhause.design.component

import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Rect

/** The edge bands of a move in px: the scroll band and its full speed per second, and the turn band. */
internal data class MoveEdges(val scroll: Float, val speed: Float, val turn: Float)

/**
 * While an item is picked up: a vertical list scrolls inside its scroll band, linear in depth up to
 * the full speed; a row turns by one item after [turnDwellNanos] inside its turn band.
 */
internal suspend fun MoveState.followEdges(edges: MoveEdges, turnDwellNanos: Long) {
    var last = withFrameNanos { it }
    var turnSince: Long? = null
    while (pickedUp != null) {
        val now = withFrameNanos { it }
        val seconds = (now - last) / NANOS_PER_SECOND
        last = now
        if (isVertical) {
            val depth = scrollDepth(y = finger.y, box = viewport, band = edges.scroll)
            if (depth != 0f) scrollBy(edges.speed * depth * seconds)
        } else {
            val forward = turnDirection(x = finger.x, box = viewport, band = edges.turn)
            val since = forward?.let { turnSince ?: now }
            turnSince = since
            if (forward != null && since != null && now - since >= turnDwellNanos) {
                turn(forward)
                turnSince = null
            }
        }
    }
}

// -1 to 1: how deep into the top (negative) or bottom band the finger is.
private fun scrollDepth(y: Float, box: Rect, band: Float): Float {
    val depth =
        when {
            y < box.top + band -> -(box.top + band - y)
            y > box.bottom - band -> y - (box.bottom - band)
            else -> 0f
        }
    return (depth / band).coerceIn(minimumValue = -1f, maximumValue = 1f)
}

// Forward in the end band, back in the start band, else null.
private fun turnDirection(x: Float, box: Rect, band: Float): Boolean? =
    when {
        x > box.right - band -> true
        x < box.left + band -> false
        else -> null
    }

private const val NANOS_PER_SECOND = 1_000_000_000f

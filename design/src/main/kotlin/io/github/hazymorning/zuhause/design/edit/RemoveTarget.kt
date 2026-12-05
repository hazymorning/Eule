package io.github.hazymorning.zuhause.design.edit

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect

/**
 * Where something held in edit mode is set down to take it off its page: the [EditBar], while a move of something that
 * can be taken off is under way ([isOffered]). The move tells where it is in the window ([moveTo]), and the bar stands
 * out while that is over it ([isOver]); when the finger lets go ([end]), the move learns whether it was set down
 * there.
 */
@Stable
public class RemoveTarget {
    public var isOffered: Boolean by mutableStateOf(false)
        private set

    public var isOver: Boolean by mutableStateOf(false)
        private set

    /** Where the target lies in the window, as of its last layout. */
    internal var bounds: Rect = Rect.Zero

    /** A move of something that can be taken off its page began. */
    public fun offer() {
        isOffered = true
        isOver = false
    }

    /**
     * The finger of the move is at [finger] in the window, and the middle of what it holds at [middle]. Either on the
     * target counts: what hangs under a finger, as a card held by its grip, is on the target before the finger is.
     */
    public fun moveTo(finger: Offset, middle: Offset = finger) {
        if (isOffered) isOver = bounds.contains(finger) || bounds.contains(middle)
    }

    /** The move ended; whether what it held was set down on the target. */
    public fun end(): Boolean {
        val isSetDown = isOffered && isOver
        isOffered = false
        isOver = false
        return isSetDown
    }
}

/** The one place to set things down to take them off their page; outside the app's screens nothing offers it. */
public val LocalRemoveTarget: ProvidableCompositionLocal<RemoveTarget> = staticCompositionLocalOf { RemoveTarget() }

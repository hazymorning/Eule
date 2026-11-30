package proto

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.DraggableState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration

/**
 * The candidate mechanism, as it would sit in :design. A card is a combinedClickable (tap, long
 * press), and a light card adds a horizontal draggable for brightness. The draggable comes first
 * in the chain so that it is the outer node: once a long press has fired, the clickable (inner)
 * consumes every following move before the draggable sees it.
 */
fun Modifier.cardInput(
    isEditing: Boolean,
    onTap: () -> Unit,
    onEdit: () -> Unit,
    onSelect: () -> Unit,
    onTapLabel: String?,
    brightness: DraggableState? = null,
    brightnessOrientation: Orientation = Orientation.Horizontal,
    onBrightnessStart: () -> Unit = {},
    onBrightnessStop: () -> Unit = {},
    clickableFirst: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
    hapticFeedbackEnabled: Boolean = true,
    onLongPress: (() -> Unit)? = null,
    onLongPressLabel: String? = "Edit",
): Modifier {
    val click =
        Modifier.combinedClickable(
            interactionSource = interactionSource,
            indication = null,
            onClickLabel = if (isEditing) "Edit" else onTapLabel,
            onLongClickLabel = if (isEditing) null else onLongPressLabel,
            onLongClick = if (isEditing) null else (onLongPress ?: onEdit),
            hapticFeedbackEnabled = hapticFeedbackEnabled,
            onClick = if (isEditing) onSelect else onTap,
        )
    val drag =
        if (brightness == null) {
            Modifier
        } else {
            Modifier.draggable(
                state = brightness,
                orientation = brightnessOrientation,
                onDragStarted = { if (!isEditing) onBrightnessStart() },
                onDragStopped = { if (!isEditing) onBrightnessStop() },
                // Up is brighter for the vertical (seed) variant.
                reverseDirection = brightnessOrientation == Orientation.Vertical,
            )
        }
    return this.then(if (clickableFirst) click.then(drag) else drag.then(click))
}

/**
 * Long press on whatever no card or control claimed: the header text, the backdrop, the gaps.
 * Children consume their own down, so awaitFirstDown (unconsumed, Main pass) only sees the rest.
 */
fun Modifier.editOnLongPress(enabled: Boolean, onEdit: () -> Unit): Modifier =
    if (!enabled) {
        this
    } else {
        pointerInput(onEdit) {
            awaitEachGesture {
                val down = awaitFirstDown()
                if (awaitLongPressOrCancellation(down.id) != null) {
                    onEdit()
                    do {
                        val event = awaitPointerEvent()
                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })
                }
            }
        }
    }

/** Within [content], a long press lasts at least [holdMillis]: the lock's hold. */
@Composable
fun HoldScope(holdMillis: Long, content: @Composable () -> Unit) {
    val base = LocalViewConfiguration.current
    val hold = remember(base, holdMillis) { HoldViewConfiguration(base, holdMillis) }
    CompositionLocalProvider(LocalViewConfiguration provides hold, content = content)
}

private class HoldViewConfiguration(base: ViewConfiguration, holdMillis: Long) : ViewConfiguration by base {
    override val longPressTimeoutMillis: Long = maxOf(holdMillis, base.longPressTimeoutMillis)
}

@Composable
fun rememberEditHaptic(): () -> Unit {
    val haptic = LocalHapticFeedback.current
    return remember(haptic) { { haptic.performHapticFeedback(HapticFeedbackType.LongPress) } }
}

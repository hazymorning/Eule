package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import io.github.hazymorning.zuhause.design.Haptics

/**
 * A group heading's grip in edit mode (components 4.7, 0.3.7): a vertical drag past the touch slop
 * picks the group up, with `Haptics.dragStart` and no long press; [onMove] gets each vertical move in
 * pixels, [onDrop] the release (also a cancel). The caller moves the group and finds its slot.
 */
public fun Modifier.groupGrip(onPickUp: () -> Unit, onMove: (Float) -> Unit, onDrop: () -> Unit): Modifier =
    composed {
        val view = LocalView.current
        pointerInput(Unit) {
            detectVerticalDragGestures(
                onDragStart = {
                    Haptics.dragStart.play(view)
                    onPickUp()
                },
                onDragEnd = onDrop,
                onDragCancel = onDrop,
            ) { change, amount ->
                change.consume()
                onMove(amount)
            }
        }
    }

package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.Haptics
import io.github.hazymorning.zuhause.design.R

/**
 * The input of cards, room cards, room tiles and the room-light bar (components 0.3.3). Outer to
 * inner: a sideways drag that sets [valueDrag], or is caught when [catchSideways], then a tap and,
 * outside edit mode, a long press that calls [onEdit] (null inside sheets). In edit mode the drag
 * stays, so a sideways move still lifts nothing, and its delta is ignored.
 */
@Suppress("LongParameterList") // The specification fixes this signature (components 0.3.3).
public fun Modifier.cardInput(
    isEditing: Boolean,
    onTap: () -> Unit,
    onTapLabel: String?,
    onEdit: (() -> Unit)?,
    valueDrag: ValueDragState?,
    catchSideways: Boolean,
    isRtl: Boolean,
    interactionSource: MutableInteractionSource,
): Modifier =
    composed {
        val view = LocalView.current
        val caught = rememberDraggableState {}
        val sideways =
            when {
                valueDrag != null && !isEditing -> Modifier.valueDrag(state = valueDrag, isRtl = isRtl)
                valueDrag != null || catchSideways -> Modifier.draggable(caught, Orientation.Horizontal)
                else -> Modifier
            }
        val edit = onEdit.takeUnless { isEditing }
        sideways.combinedClickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            onClickLabel = onTapLabel,
            onLongClickLabel = edit?.let { stringResource(R.string.edit_enter_action) },
            onLongClick =
            edit?.let { enterEdit ->
                {
                    Haptics.editStart.play(view)
                    enterEdit()
                }
            },
            hapticFeedbackEnabled = false,
            onClick = onTap,
        )
    }

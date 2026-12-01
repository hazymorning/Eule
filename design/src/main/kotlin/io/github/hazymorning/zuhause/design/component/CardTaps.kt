package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import io.github.hazymorning.zuhause.design.Haptics

/**
 * The input of a card that is no hold surface: a tap runs [operation] (or opens the unavailable
 * sheet, or says "Not connected"), a long press opens edit mode, and a sideways drag sets
 * [valueDrag] or is caught.
 */
@Suppress("LongParameterList") // It passes on Modifier.cardInput, whose signature the specification fixes.
internal fun Modifier.tapInput(
    condition: CardCondition,
    message: CardMessage,
    onOpenUnavailable: () -> Unit,
    onEdit: (() -> Unit)?,
    interactionSource: MutableInteractionSource,
    edit: CardEdit? = null,
    onTapLabel: String? = null,
    valueDrag: ValueDragState? = null,
    operation: () -> Unit,
): Modifier =
    if (edit != null && edit.isEditing) {
        editInput(edit = edit, interactionSource = interactionSource)
    } else {
        operatingInput(
            condition = condition,
            message = message,
            onOpenUnavailable = onOpenUnavailable,
            onEdit = onEdit,
            interactionSource = interactionSource,
            onTapLabel = onTapLabel,
            valueDrag = valueDrag,
            operation = operation,
        )
    }

@Suppress("LongParameterList") // As tapInput.
private fun Modifier.operatingInput(
    condition: CardCondition,
    message: CardMessage,
    onOpenUnavailable: () -> Unit,
    onEdit: (() -> Unit)?,
    interactionSource: MutableInteractionSource,
    onTapLabel: String?,
    valueDrag: ValueDragState?,
    operation: () -> Unit,
): Modifier =
    composed {
        val view = LocalView.current
        cardInput(
            isEditing = false,
            onTap = {
                message.operate(
                    condition = condition,
                    view = view,
                    onOpenUnavailable = onOpenUnavailable,
                    operation = operation,
                )
            },
            onTapLabel = onTapLabel,
            onEdit = onEdit,
            valueDrag = valueDrag,
            catchSideways = true,
            isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl,
            interactionSource = interactionSource,
        )
    }

/** A tap that toggles, with `Haptics.toggleOn` or `toggleOff`; unknown turns on. */
@Suppress("LongParameterList") // It passes on Modifier.cardInput, whose signature the specification fixes.
internal fun Modifier.toggleInput(
    isOn: Boolean?,
    condition: CardCondition,
    message: CardMessage,
    onToggle: () -> Unit,
    onOpenUnavailable: () -> Unit,
    onEdit: (() -> Unit)?,
    interactionSource: MutableInteractionSource,
    edit: CardEdit? = null,
    valueDrag: ValueDragState? = null,
): Modifier =
    composed {
        val view = LocalView.current
        tapInput(
            condition = condition,
            message = message,
            onOpenUnavailable = onOpenUnavailable,
            onEdit = onEdit,
            edit = edit,
            interactionSource = interactionSource,
            valueDrag = valueDrag,
        ) {
            (if (isOn == true) Haptics.toggleOff else Haptics.toggleOn).play(view)
            onToggle()
        }
    }

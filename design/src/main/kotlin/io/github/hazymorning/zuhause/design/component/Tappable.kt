package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import io.github.hazymorning.zuhause.design.Haptics
import io.github.hazymorning.zuhause.design.R

/**
 * A pressable element on Home, a room or All rooms that is no card (components 0.3.3): a tap, and a
 * long press that opens edit mode with `Haptics.editStart` while [onEdit] is given. It presses as
 * every component does; [interactionSource] lets the element read its press.
 */
public fun Modifier.tappable(
    onTap: () -> Unit,
    onTapLabel: String?,
    onEdit: (() -> Unit)?,
    interactionSource: MutableInteractionSource? = null,
): Modifier =
    composed {
        val view = LocalView.current
        combinedClickable(
            interactionSource = interactionSource ?: remember { MutableInteractionSource() },
            indication = LocalIndication.current,
            role = Role.Button,
            onClickLabel = onTapLabel,
            onLongClickLabel = onEdit?.let { stringResource(R.string.edit_enter_action) },
            onLongClick =
            onEdit?.let { enterEdit ->
                {
                    Haptics.editStart.play(view)
                    enterEdit()
                }
            },
            hapticFeedbackEnabled = false,
            onClick = onTap,
        )
    }

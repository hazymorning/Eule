package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.R
import kotlin.time.Duration

/**
 * The input of a hold surface (components 0.3.5): a hold of the user's long-press timeout plus
 * [margin], fixed at touch-down, while [isHoldable]. In edit mode ([edit]) there is no hold: a tap
 * opens the card edit sheet.
 */
@Suppress("LongParameterList") // It passes on Modifier.hold, whose signature the specification fixes.
internal fun Modifier.holdInput(
    state: HoldState,
    isHoldable: Boolean,
    margin: Duration,
    onExplain: () -> Unit,
    onComplete: () -> Unit,
    edit: CardEdit,
    interactionSource: MutableInteractionSource,
): Modifier =
    if (edit.isEditing) {
        editInput(edit = edit, interactionSource = interactionSource)
    } else {
        composed {
            hold(
                state = state,
                enabled = isHoldable,
                holdMillis = LocalViewConfiguration.current.longPressTimeoutMillis + margin.inWholeMilliseconds,
                onExplain = onExplain,
                onComplete = onComplete,
                interactionSource = interactionSource,
            )
        }
    }

/** The hold track's colours for a card held from `lit` or from `surface` (foundations 9.2). */
@Composable
internal fun holdTrackColours(isLit: Boolean): HoldTrackColours {
    val palette = AppTheme.palette
    return if (isLit) {
        HoldTrackColours(track = palette.holdTrackOnLit, progress = palette.holdProgressOnLit, tick = palette.onLit)
    } else {
        HoldTrackColours(track = palette.holdTrack, progress = palette.holdProgress, tick = palette.onSurfaceMuted)
    }
}

/**
 * What TalkBack reads of a hold surface (components 0.3.8): "Front Door Lock, locked", a Button
 * whose tap explains. Its long click is the hold, labelled [holdLabel] ("Unlock"), so TalkBack's
 * double-tap-and-hold runs the real hold; another service's long click, and the custom action of
 * the same name, open the hold confirm sheet instead. "Edit" opens edit mode.
 */
@Composable
internal fun holdSurfaceSemantics(
    name: String,
    room: String?,
    state: String,
    holdLabel: String,
    onOpenHoldConfirm: () -> Unit,
    onEdit: (() -> Unit)?,
    condition: CardCondition,
): SemanticsPropertyReceiver.() -> Unit {
    val description =
        room?.let { stringResource(R.string.card_description_room, name, it, state) }
            ?: stringResource(R.string.card_description, name, state)
    val edit = stringResource(R.string.edit_enter_action)
    val confirm = {
        onOpenHoldConfirm()
        true
    }
    return {
        contentDescription = description
        role = Role.Button
        liveRegion = LiveRegionMode.Polite
        if (condition.isOperable) {
            onLongClick(label = holdLabel, action = confirm)
            customActions =
                listOfNotNull(
                    CustomAccessibilityAction(label = holdLabel, action = confirm),
                    onEdit?.let { enterEdit ->
                        CustomAccessibilityAction(label = edit) {
                            enterEdit()
                            true
                        }
                    },
                )
        }
    }
}

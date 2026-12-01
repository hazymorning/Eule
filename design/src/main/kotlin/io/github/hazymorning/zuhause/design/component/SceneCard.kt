package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import io.github.hazymorning.zuhause.design.Haptics
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Timing
import kotlinx.coroutines.delay

/**
 * The card of a scene or script (components 3.10): a tap runs it. It has no off: after a run it is
 * lit with "Done" for `Timing.sceneDoneDwell`; a script that reports [isRunning] is lit with
 * "Running" until it stops.
 */
@Composable
public fun SceneCard(
    name: String,
    @DrawableRes icon: Int,
    size: CardSize,
    isRunning: Boolean,
    onRun: () -> Unit,
    onOpenUnavailable: () -> Unit,
    onEdit: (() -> Unit)?,
    modifier: Modifier = Modifier,
    room: String? = null,
    image: ImageBitmap? = null,
    isPending: Boolean = false,
    isError: Boolean = false,
    isUnavailable: Boolean = false,
    isDisabled: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
    isEditing: Boolean = false,
    isHidden: Boolean = false,
    isPickedUp: Boolean = false,
    onMoveEarlier: (() -> Unit)? = null,
    onMoveLater: (() -> Unit)? = null,
    onResize: ((CardSize) -> Unit)? = null,
    onHide: (() -> Unit)? = null,
    onShow: (() -> Unit)? = null,
    onPin: (() -> Unit)? = null,
    onUnpin: (() -> Unit)? = null,
) {
    val edit =
        CardEdit(
            name = name,
            isEditing = isEditing,
            isHidden = isHidden,
            isPickedUp = isPickedUp,
            size = size,
            sizes = smallAndWide,
            onEdit = onEdit,
            onMoveEarlier = onMoveEarlier,
            onMoveLater = onMoveLater,
            onResize = onResize,
            onHide = onHide,
            onShow = onShow,
            onPin = onPin,
            onUnpin = onUnpin,
        )
    val condition =
        CardCondition(
            isUnavailable = isUnavailable,
            isDisabled = isDisabled,
            isError = isError,
            isPending = isPending,
        )
    var isDone by remember { mutableStateOf(false) }
    var wasPending by remember { mutableStateOf(isPending) }
    LaunchedEffect(key1 = isPending, key2 = isError) {
        // A run Home Assistant confirmed: pending ended without an error.
        val hasRun = wasPending && !isPending && !isError
        wasPending = isPending
        if (hasRun) {
            isDone = true
            delay(Timing.sceneDoneDwell)
            isDone = false
        }
    }
    SceneCardContent(
        name = name,
        icon = icon,
        size = size,
        isRunning = isRunning,
        isDone = isDone,
        condition = condition,
        onRun = onRun,
        onOpenUnavailable = onOpenUnavailable,
        onEdit = onEdit,
        edit = edit,
        modifier = modifier,
        room = room,
        image = image,
        interactionSource = interactionSource ?: remember { MutableInteractionSource() },
    )
}

@Composable
internal fun SceneCardContent(
    name: String,
    @DrawableRes icon: Int,
    size: CardSize,
    isRunning: Boolean,
    isDone: Boolean,
    condition: CardCondition,
    onRun: () -> Unit,
    onOpenUnavailable: () -> Unit,
    onEdit: (() -> Unit)?,
    modifier: Modifier = Modifier,
    edit: CardEdit = CardEdit.resting(name = name, size = size),
    room: String? = null,
    image: ImageBitmap? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val view = LocalView.current
    val message = rememberCardMessage()
    val line =
        when {
            condition.isUnavailable -> StateLine(text = stringResource(R.string.card_unavailable))
            condition.isError -> StateLine(text = stringResource(R.string.card_error), isError = true)
            condition.isPending -> StateLine(text = stringResource(R.string.card_scene_starting), isPending = true)
            isRunning -> StateLine(text = stringResource(R.string.card_scene_running))
            isDone -> StateLine(text = stringResource(R.string.card_scene_done))
            else -> StateLine(text = "")
        }
    val isLit = (condition.isPending || isRunning || isDone) && !condition.isError
    ErrorHaptic(condition.isError)
    ControlCard(
        name = name,
        icon = icon,
        size = drawnSize(size.atMost(CardSize.Wide)),
        colours = rememberCardColours(fill = if (isLit) CardFill.Lit else CardFill.Unlit, condition = condition),
        condition = condition,
        line = line.shown(message = message, room = room),
        interactionSource = interactionSource,
        semantics =
        cardSemantics(
            name = stringResource(R.string.card_scene_description, name),
            room = room,
            state = message.text ?: line.text,
            role = Role.Button,
            condition = condition,
            isAnnounced = message.text != null,
        ),
        onEdit = onEdit,
        edit = edit,
        modifier =
        modifier.tapInput(
            condition = condition,
            message = message,
            onOpenUnavailable = onOpenUnavailable,
            onEdit = onEdit,
            edit = edit,
            interactionSource = interactionSource,
            onTapLabel = stringResource(R.string.card_run_action),
        ) {
            Haptics.run.play(view)
            onRun()
        },
        image = image,
    )
}

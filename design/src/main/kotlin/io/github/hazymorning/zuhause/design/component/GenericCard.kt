package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import io.github.hazymorning.zuhause.design.R

/**
 * The card of a control whose card type is Generic (components 3.16), Small or Wide, with no handle.
 * One that toggles ([isOn] not null: a fan, a humidifier, a remote) toggles on a tap exactly as a
 * switch card. One that does not ([isOn] null) never sends: a tap opens its sheet, its state line is
 * Home Assistant's [state] in the app's words where it has them, else as sent, and it is lit only
 * while that state is on.
 */
@Composable
public fun GenericCard(
    name: String,
    @DrawableRes icon: Int,
    size: CardSize,
    isOn: Boolean?,
    state: String?,
    onToggle: () -> Unit,
    onOpenDetails: () -> Unit,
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
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val message = rememberCardMessage()
    val toggles = isOn != null
    val condition =
        CardCondition(
            isUnavailable = isUnavailable,
            isDisabled = isDisabled,
            isError = isError && toggles,
            isPending = isPending && toggles,
        )
    val isLit = if (toggles) isOn == true else state == STATE_ON
    val line =
        cardLine(
            condition = condition,
            settled = if (toggles) onOffText(isOn) else stateText(state),
            pending = switchingText(isOn = isOn == true),
        )
    if (toggles) ErrorHaptic(condition.isError)
    val input =
        if (toggles) {
            Modifier.toggleInput(
                isOn = isOn,
                condition = condition,
                message = message,
                onToggle = onToggle,
                onOpenUnavailable = onOpenUnavailable,
                onEdit = onEdit,
                edit = edit,
                interactionSource = source,
            )
        } else {
            Modifier.tapInput(
                condition = condition,
                message = message,
                onOpenUnavailable = onOpenUnavailable,
                onEdit = onEdit,
                edit = edit,
                interactionSource = source,
                operation = onOpenDetails,
            )
        }
    ControlCard(
        name = name,
        icon = icon,
        size = drawnSize(size.atMost(CardSize.Wide)),
        colours = rememberCardColours(fill = if (isLit) CardFill.Lit else CardFill.Unlit, condition = condition),
        condition = condition,
        line = line.shown(message = message, room = room),
        interactionSource = source,
        semantics =
        cardSemantics(
            name = name,
            room = room,
            state = message.text ?: line.text,
            role = if (toggles) Role.Switch else Role.Button,
            condition = condition,
            isAnnounced = message.text != null,
        ),
        onEdit = onEdit,
        edit = edit,
        modifier = modifier.then(input),
        image = image,
    )
}

// Home Assistant's state in the app's words where copy.md has them, else as sent; "Unknown" without one.
@Composable
private fun stateText(state: String?): String =
    when (state) {
        null -> onOffText(isOn = null)
        STATE_ON -> onOffText(isOn = true)
        STATE_OFF -> onOffText(isOn = false)
        else -> genericWords[state]?.let { stringResource(it) } ?: state
    }

private const val STATE_ON = "on"
private const val STATE_OFF = "off"

// Home Assistant's states of a vacuum, a lawn mower and the like; "error" is said as "Needs help".
private val genericWords =
    mapOf(
        "idle" to R.string.card_generic_idle,
        "paused" to R.string.card_generic_paused,
        "running" to R.string.card_generic_running,
        "cleaning" to R.string.card_generic_cleaning,
        "docked" to R.string.card_generic_docked,
        "returning" to R.string.card_generic_returning,
        "error" to R.string.card_generic_needs_help,
        "standby" to R.string.card_generic_standby,
    )

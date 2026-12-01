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
 * while that state is on. [isUserData] marks a state that is the user's own data (a select's option,
 * a number's value with its unit), shown as sent; an empty [state] (a button) shows no state line.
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
    isUserData: Boolean = false,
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
            settled = if (toggles) onOffText(isOn) else stateText(state = state, isUserData = isUserData),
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

// Home Assistant's state in the app's words where copy.md has them ("Generic states"), else as
// sent; the user's own data (a select's option, a number's value) always as sent; "Unknown" without one.
@Composable
private fun stateText(state: String?, isUserData: Boolean): String =
    when {
        state == null -> onOffText(isOn = null)
        isUserData -> state
        else -> genericWords[state]?.let { stringResource(it) } ?: state
    }

private const val STATE_ON = "on"

// The fixed states of the Generic domains: on/off domains, vacuum, lawn mower, alarm panel and
// water heater. No two of these domains use one state for different things.
private val genericWords =
    mapOf(
        STATE_ON to R.string.card_on,
        "off" to R.string.card_off,
        "unknown" to R.string.card_unknown,
        "idle" to R.string.card_generic_idle,
        "paused" to R.string.card_generic_paused,
        "running" to R.string.card_generic_running,
        "cleaning" to R.string.card_generic_cleaning,
        "mowing" to R.string.card_generic_mowing,
        "docked" to R.string.card_generic_docked,
        "returning" to R.string.card_generic_returning,
        "error" to R.string.card_generic_needs_help,
        "standby" to R.string.card_generic_standby,
        "disarmed" to R.string.card_generic_disarmed,
        "armed_home" to R.string.card_generic_armed_home,
        "armed_away" to R.string.card_generic_armed_away,
        "armed_night" to R.string.card_generic_armed_night,
        "armed_vacation" to R.string.card_generic_armed_vacation,
        "armed_custom_bypass" to R.string.card_generic_armed_custom,
        "arming" to R.string.card_generic_arming,
        "disarming" to R.string.card_generic_disarming,
        "pending" to R.string.card_generic_alarm_pending,
        "triggered" to R.string.card_generic_triggered,
        "eco" to R.string.card_generic_eco,
        "electric" to R.string.card_generic_electric,
        "gas" to R.string.card_generic_gas,
        "heat_pump" to R.string.card_generic_heat_pump,
        "high_demand" to R.string.card_generic_high_demand,
        "performance" to R.string.card_generic_performance,
    )

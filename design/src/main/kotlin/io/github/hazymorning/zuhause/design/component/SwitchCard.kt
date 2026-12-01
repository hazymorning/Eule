package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.R

/**
 * The card of a switch or outlet (components 3.6): a tap toggles. [isOn] is null while Home
 * Assistant has no value; [watts] is the device's power reading, shown while on. Switch cards have
 * no large size: a large one is drawn wide.
 */
@Composable
public fun SwitchCard(
    name: String,
    @DrawableRes icon: Int,
    size: CardSize,
    isOn: Boolean?,
    watts: Double?,
    onToggle: () -> Unit,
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
    val condition =
        CardCondition(
            isUnavailable = isUnavailable,
            isDisabled = isDisabled,
            isError = isError,
            isPending = isPending,
        )
    val power =
        watts?.let { power ->
            Formats.valueWithUnit(
                value = power,
                unit = WATT,
                precision = null,
                locale = LocalConfiguration.current.locales[0],
            )
        }
    val settled = if (isOn == true && power != null) stringResource(R.string.card_on_power, power) else onOffText(isOn)
    val line = cardLine(condition = condition, settled = settled, pending = switchingText(isOn = isOn == true))
    ErrorHaptic(condition.isError)
    ControlCard(
        name = name,
        icon = icon,
        size = drawnSize(size.atMost(CardSize.Wide)),
        colours = rememberCardColours(fill = if (isOn == true) CardFill.Lit else CardFill.Unlit, condition = condition),
        condition = condition,
        line = line.shown(message = message, room = room),
        interactionSource = source,
        semantics =
        cardSemantics(
            name = name,
            room = room,
            state = message.text ?: line.text,
            role = Role.Switch,
            condition = condition,
            isAnnounced = message.text != null,
        ),
        onEdit = onEdit,
        edit = edit,
        modifier =
        modifier.toggleInput(
            isOn = isOn,
            condition = condition,
            message = message,
            onToggle = onToggle,
            onOpenUnavailable = onOpenUnavailable,
            onEdit = onEdit,
            edit = edit,
            interactionSource = source,
        ),
        image = image,
    )
}

private const val WATT = "W"

package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import io.github.hazymorning.zuhause.design.Haptics

/**
 * The card of any other control (components 3.1: a fan, a vacuum, an input). One that can toggle
 * ([isOn] not null) toggles on a tap like a switch; one that cannot shows its [state] as Home
 * Assistant words it and opens its sheet. The specification has no section of its own for this
 * card; it follows the switch card.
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
) {
    val view = LocalView.current
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val message = rememberCardMessage()
    val condition =
        CardCondition(
            isUnavailable = isUnavailable,
            isDisabled = isDisabled,
            isError = isError,
            isPending = isPending,
        )
    val canToggle = isOn != null
    val line =
        cardLine(
            condition = condition,
            settled = state ?: onOffText(isOn),
            pending = switchingText(isOn = isOn == true),
        )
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
            role = if (canToggle) Role.Switch else Role.Button,
            condition = condition,
            isAnnounced = message.text != null,
        ),
        onEdit = onEdit,
        modifier =
        modifier.tapInput(
            condition = condition,
            message = message,
            onOpenUnavailable = onOpenUnavailable,
            onEdit = onEdit,
            interactionSource = source,
        ) {
            if (canToggle) {
                (if (isOn == true) Haptics.toggleOff else Haptics.toggleOn).play(view)
                onToggle()
            } else {
                onOpenDetails()
            }
        },
        image = image,
    )
}

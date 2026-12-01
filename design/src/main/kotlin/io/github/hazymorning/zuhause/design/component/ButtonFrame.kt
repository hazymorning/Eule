package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.Alphas
import io.github.hazymorning.zuhause.design.Haptic
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles

/**
 * A pill-shaped button (components 2.1, 2.2): text in `strong` after an optional icon, or a
 * [PendingRing] in its place while [isPending]. The text is never cut: where the width ends, it wraps
 * and the button grows in height.
 */
@Composable
internal fun ButtonFrame(
    text: String,
    @DrawableRes icon: Int?,
    roles: ButtonRoles,
    onTap: () -> Unit,
    isLarge: Boolean,
    isEnabled: Boolean,
    isPending: Boolean,
    haptic: Haptic?,
    sidePadding: Dp,
    contentAlignment: Alignment.Horizontal,
    modifier: Modifier = Modifier,
    dimsWhenDisabled: Boolean = true,
) {
    val view = LocalView.current
    val interactionSource = rememberInteractionSource()
    val pressed = rememberPressFraction(interactionSource)
    val alpha = if (isEnabled || !dimsWhenDisabled) 1f else Alphas.disabledControl
    // A pill at one line; a button whose text wraps keeps the pill's corners, not a disc's.
    val shape = RoundedCornerShape(if (isLarge) Radii.buttonLarge else Radii.button)
    val content = roles.content.copy(alpha = roles.content.alpha * alpha)
    val pressedFill = roles.pressedFill ?: roles.fill
    val surface =
        roles.fill?.let { fill ->
            Modifier.surfaceFill(shape) {
                val shown = lerp(start = fill, stop = pressedFill ?: fill, fraction = pressed())
                shown.copy(alpha = shown.alpha * alpha)
            }
        } ?: Modifier
    val tap =
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            enabled = isEnabled && !isPending,
            role = Role.Button,
            onClick = {
                haptic?.play(view)
                onTap()
            },
        )
    Row(
        modifier
            .heightIn(min = if (isLarge) Sizes.buttonHeightLarge else Sizes.buttonHeight)
            .touchTargetOutline()
            .then(surface)
            .then(tap)
            .padding(horizontal = sidePadding, vertical = Spacing.s2),
        horizontalArrangement = Arrangement.spacedBy(Spacing.inlineGap, contentAlignment),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            isPending -> {
                PendingRing(colour = { content })
            }

            icon != null -> {
                Icon(
                    icon = icon,
                    size = stateLineIconSize(IconSizes.inline),
                    colour = content,
                    description = null,
                )
            }
        }
        AppText(text = text, style = TextStyles.strong, colour = content)
    }
}

/** The side padding of a button: `Spacing.s5` normal, `Spacing.s6` large. */
internal fun buttonSidePadding(isLarge: Boolean): Dp = if (isLarge) Spacing.s6 else Spacing.s5

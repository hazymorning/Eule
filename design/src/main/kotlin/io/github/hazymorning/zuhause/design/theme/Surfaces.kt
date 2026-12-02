package io.github.hazymorning.zuhause.design.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/** The raised face of an active card, a sheet block or a settings group: surface, hairline rim, soft shadow. */
@Composable
internal fun Modifier.raised(shape: Shape): Modifier {
    val colours = Zuhause.colours
    return dropShadow(shape = shape, shadow = cardShadow(colours))
        .background(color = colours.surface, shape = shape)
        .border(width = Sizes.hairline, color = colours.rim, shape = shape)
}

/**
 * A face of [colour] that is [raise] of the way raised, from flat (0) to [raised] (1): the shadow and the rim come and
 * go with it, so a card that turns on lifts instead of jumping.
 */
@Composable
internal fun Modifier.raisedBy(raise: Float, colour: Color, shape: Shape): Modifier {
    val colours = Zuhause.colours
    return dropShadow(shape = shape, shadow = cardShadow(colours, strength = raise))
        .background(color = colour, shape = shape)
        .border(width = Sizes.hairline, color = colours.rim.copy(alpha = colours.rim.alpha * raise), shape = shape)
}

internal fun cardShadow(colours: Colours, strength: Float = 1f): Shadow =
    Shadow(
        radius = if (colours.isDark) Sizes.shadowRadiusDark else Sizes.shadowRadius,
        color = colours.shadow.copy(alpha = colours.shadow.alpha * strength),
        offset = DpOffset(x = 0.dp, y = Sizes.shadowOffset),
    )

internal fun floatingShadow(colours: Colours): Shadow =
    Shadow(
        radius = Sizes.floatingShadowRadius,
        color = colours.floatingShadow,
        offset = DpOffset(x = 0.dp, y = Sizes.floatingShadowOffset),
    )

/**
 * A tap target that dims a little while pressed and brightens again when let go. The dimming is the only indication:
 * there is no ripple and no zoom in this kit.
 */
@Composable
internal fun Modifier.tappable(
    onTap: () -> Unit,
    role: Role = Role.Button,
    label: String? = null,
    isEnabled: Boolean = true,
): Modifier {
    val interactions = remember { MutableInteractionSource() }
    val isPressed by interactions.collectIsPressedAsState()
    val shown by animateFloatAsState(
        targetValue = if (isPressed) Motion.pressDim else 1f,
        animationSpec = Motion.dim(),
        label = "press",
    )
    return graphicsLayer { alpha = shown }.clickable(
        interactionSource = interactions,
        indication = null,
        enabled = isEnabled,
        onClickLabel = label,
        role = role,
        onClick = onTap,
    )
}

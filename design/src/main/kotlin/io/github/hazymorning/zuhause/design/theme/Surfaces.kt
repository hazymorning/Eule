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

internal fun cardShadow(colours: Colours): Shadow =
    Shadow(
        radius = if (colours.isDark) Sizes.shadowRadiusDark else Sizes.shadowRadius,
        color = colours.shadow,
        offset = DpOffset(x = 0.dp, y = Sizes.shadowOffset),
    )

internal fun floatingShadow(colours: Colours): Shadow =
    Shadow(
        radius = Sizes.floatingShadowRadius,
        color = colours.floatingShadow,
        offset = DpOffset(x = 0.dp, y = Sizes.floatingShadowOffset),
    )

/**
 * A tap target that sinks a little on a spring while pressed. The press is the only indication:
 * there is no ripple in this kit.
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
    val scale by animateFloatAsState(
        targetValue = if (isPressed) Motion.pressScale else 1f,
        animationSpec = Motion.press(),
        label = "press",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }.clickable(
        interactionSource = interactions,
        indication = null,
        enabled = isEnabled,
        onClickLabel = label,
        role = role,
        onClick = onTap,
    )
}

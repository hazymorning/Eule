package io.github.hazymorning.zuhause.design.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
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

/**
 * An active surface: [Colours.surfaceActive], and in the light theme the faint two-layer shadow that lifts it off the
 * canvas. The dark theme lifts it by its tone alone.
 */
@Composable
public fun Modifier.raised(shape: Shape, face: Color = Zuhause.colours.surfaceActive): Modifier =
    raisedBy(raise = 1f, face = face, shape = shape)

/**
 * A face of [face] that is [raise] of the way raised, from flat (0) to raised (1): its shadow comes and goes with it,
 * so a tile that turns on lifts instead of jumping.
 */
@Composable
public fun Modifier.raisedBy(raise: Float, face: Color, shape: Shape): Modifier {
    val colours = Zuhause.colours
    if (colours.isDark || raise == 0f) return background(face, shape)
    return dropShadow(shape, Shadow(radius = 12.dp, color = colours.shadow.copy(alpha = 0.03f * raise), offset = near))
        .dropShadow(shape, Shadow(radius = 2.dp, color = colours.shadow.copy(alpha = 0.04f * raise), offset = close))
        .background(face, shape)
}

/** The lift of something that floats over the screen, such as the D-pad's OK disc. */
@Composable
public fun Modifier.floating(shape: Shape, face: Color): Modifier {
    val colours = Zuhause.colours
    val alpha = if (colours.isDark) 0.42f else 0.09f
    val shadow = if (colours.isDark) Color.Black else colours.shadow
    return dropShadow(shape, Shadow(radius = 14.dp, color = shadow.copy(alpha = alpha), offset = DpOffset(0.dp, 4.dp)))
        .background(face, shape)
}

private val close = DpOffset(x = 0.dp, y = 1.dp)
private val near = DpOffset(x = 0.dp, y = 4.dp)

/**
 * A tap target that dims a little while pressed and brightens again when let go. The dimming is the only indication:
 * there is no ripple and no zoom in this kit.
 */
@Composable
public fun Modifier.tappable(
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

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
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/**
 * A face that is on: [Colours.surfaceOn], and in the light theme the faint two-layer shadow that lifts it off the
 * page. The dark theme lifts it by its tone alone.
 */
@Composable
public fun Modifier.raised(shape: Shape, face: Color = Zuhause.colours.surfaceOn): Modifier =
    raisedBy(raise = 1f, face = face, shape = shape)

/**
 * A face of [face] that is [raise] of the way raised, from flat (0) to raised (1): its shadow comes and goes with it,
 * so a tile that turns on lifts instead of jumping. In the dark theme its tone alone lifts it.
 */
@Composable
public fun Modifier.raisedBy(raise: Float, face: Color, shape: Shape): Modifier {
    val colours = Zuhause.colours
    if (colours.isDark || raise == 0f) return face(face, shape)
    return dropShadow(shape, Shadow(radius = 12.dp, color = colours.shadow.copy(alpha = 0.03f * raise), offset = near))
        .dropShadow(shape, Shadow(radius = 2.dp, color = colours.shadow.copy(alpha = 0.04f * raise), offset = close))
        .background(face, shape)
}

/**
 * A flat face of [face] in [shape]. Its tone alone sets it off what lies under it: no face in this kit has an outline,
 * in either theme.
 */
public fun Modifier.face(face: Color, shape: Shape): Modifier = background(face, shape)

/** The lift of something that floats over the screen, such as the D-pad's OK disc. */
@Composable
public fun Modifier.floating(shape: Shape, face: Color): Modifier {
    val colours = Zuhause.colours
    val alpha = if (colours.isDark) 0.42f else 0.09f
    val shadow = if (colours.isDark) Color.Black else colours.shadow
    return dropShadow(shape, Shadow(radius = 14.dp, color = shadow.copy(alpha = alpha), offset = DpOffset(0.dp, 4.dp)))
        .background(face, shape)
}

/**
 * The lift of the block docked at the screen's bottom edge, the player over the navigation: a shadow cast upwards over
 * what scrolls under it, a wide one over a close one along the edge, as a card's. It marks the edge even where a white
 * card lies under the white navigation, about 7 % darker there, and fades out within 24 dp, so it leaves what lies
 * above untouched.
 */
@Composable
public fun Modifier.docked(): Modifier {
    val colours = Zuhause.colours
    val wide = if (colours.isDark) DOCK_WIDE_DARK else DOCK_WIDE_LIGHT
    val edge = if (colours.isDark) DOCK_EDGE_DARK else DOCK_EDGE_LIGHT
    return dropShadow(RectangleShape, Shadow(radius = 24.dp, color = colours.shadow.copy(alpha = wide), offset = up))
        .dropShadow(RectangleShape, Shadow(radius = 2.dp, color = colours.shadow.copy(alpha = edge), offset = upClose))
}

private const val DOCK_WIDE_LIGHT = 0.08f
private const val DOCK_WIDE_DARK = 0.45f
private const val DOCK_EDGE_LIGHT = 0.05f
private const val DOCK_EDGE_DARK = 0.35f
private val up = DpOffset(x = 0.dp, y = (-6).dp)
private val upClose = DpOffset(x = 0.dp, y = (-1).dp)

private val close = DpOffset(x = 0.dp, y = 1.dp)
private val near = DpOffset(x = 0.dp, y = 4.dp)

/**
 * A tap target that dims a little while pressed and brightens again when let go. The dimming is the only indication:
 * there is no ripple and no zoom in this kit. A control in the accent does not dim ([isDimmed]): it takes the accent's
 * pressed shade instead, by the presses of [interactions].
 */
@Composable
public fun Modifier.tappable(
    onTap: () -> Unit,
    role: Role = Role.Button,
    label: String? = null,
    isEnabled: Boolean = true,
    interactions: MutableInteractionSource? = null,
    isDimmed: Boolean = true,
): Modifier {
    val own = remember { MutableInteractionSource() }
    val source = interactions ?: own
    val isPressed by source.collectIsPressedAsState()
    val shown by animateFloatAsState(
        targetValue = if (isPressed && isDimmed) Motion.pressDim else 1f,
        animationSpec = Motion.dim(),
        label = "press",
    )
    return graphicsLayer { alpha = shown }.clickable(
        interactionSource = source,
        indication = null,
        enabled = isEnabled,
        onClickLabel = label,
        role = role,
        onClick = onTap,
    )
}

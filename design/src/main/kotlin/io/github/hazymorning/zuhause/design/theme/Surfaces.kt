package io.github.hazymorning.zuhause.design.theme

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset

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
 * The face of a block that holds content, such as the weather's figures: raised ([raised]) on the page, and flat on a
 * face that floats or is on ([OnSurface]), such as a sheet, where a shadow would lift it off what is already lifted.
 * There a shade off that face sets it apart: the page's tone in the light theme, a face that is on in the dark one.
 */
@Composable
public fun Modifier.block(shape: Shape): Modifier {
    if (!Zuhause.isOnSurface) return raised(shape)
    val colours = Zuhause.colours
    return face(if (colours.isDark) colours.surfaceOn else colours.bg, shape)
}

/**
 * Animates the size of what it holds as that changes, as `animateContentSize` does, without cutting off the shadows of
 * the raised faces in it: such an animation clips what it holds to its bounds, so it gets the room a shadow takes
 * around them, which the element lies over, as the shadows do, without taking it up in the layout.
 */
public fun Modifier.animateSizeWithShadows(spec: FiniteAnimationSpec<IntSize>): Modifier =
    overhang(SHADOW_ROOM).animateContentSize(spec).padding(SHADOW_ROOM)

// Lies [room] over its bounds on every side: what it holds is measured and drawn that much larger, yet takes up only
// its own size, so the layout around it stays as it was.
private fun Modifier.overhang(room: Dp): Modifier =
    layout { measurable, constraints ->
        val px = room.roundToPx()
        val placeable = measurable.measure(constraints.offset(horizontal = 2 * px, vertical = 2 * px))
        val width = (placeable.width - 2 * px).coerceAtLeast(minimumValue = 0)
        val height = (placeable.height - 2 * px).coerceAtLeast(minimumValue = 0)
        layout(width, height) { placeable.place(x = -px, y = -px) }
    }

// How far the shadow of a raised face reaches past it: its wide shadow's blur and its fall.
private val SHADOW_ROOM = 16.dp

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

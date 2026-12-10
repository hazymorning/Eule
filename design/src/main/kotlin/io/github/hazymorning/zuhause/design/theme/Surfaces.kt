package io.github.hazymorning.zuhause.design.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalGraphicsContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset

/**
 * A face of [face] that is [raise] of the way raised, from flat (0) to raised (1), as high as its [lift]: its shadow
 * comes and goes with it, so a tile that turns on lifts instead of jumping. In the dark theme its tone alone lifts it.
 */
@Composable
public fun Modifier.raisedBy(raise: Float, face: Color, shape: Shape, lift: Lift = Lift.Card): Modifier =
    raisedShadow(raise = raise, shape = shape, lift = lift).face(face, shape)

/**
 * The shadow alone of a face that is [raise] of the way raised by its [lift], for a face drawn apart over it, such as
 * a button's, which dims while it is pressed as its shadow stays whole. In the dark theme it casts none.
 */
@Composable
public fun Modifier.raisedShadow(raise: Float, shape: Shape, lift: Lift): Modifier {
    val colours = Zuhause.colours
    if (colours.isDark || raise == 0f) return this
    val wide =
        Shadow(
            radius = lift.wide,
            color = colours.shadow,
            offset = DpOffset(x = 0.dp, y = lift.wideFall),
            alpha = raise * lift.wideAlpha,
        )
    val close =
        Shadow(
            radius = lift.close,
            color = colours.shadow,
            offset = DpOffset(x = 0.dp, y = lift.closeFall),
            alpha = raise * lift.closeAlpha,
        )
    return dropShadow(shape, wide).dropShadow(shape, close)
}

/**
 * How high a face stands raised off what it lies on, by the two shadows it casts in the light theme: a soft one under
 * it ([wide], falling [wideFall]) and a close one along its edge ([close], falling [closeFall]), which lift it without
 * an outline. Each is as large as what casts it.
 */
public enum class Lift(
    internal val wide: Dp,
    internal val wideAlpha: Float,
    internal val wideFall: Dp,
    internal val close: Dp,
    internal val closeAlpha: Float,
    internal val closeFall: Dp,
) {
    /** A tile's or a card's face, such as a tile that is on: wide and low. */
    Card(wide = 12.dp, wideAlpha = 0.03f, wideFall = 4.dp, close = 2.dp, closeAlpha = 0.04f, closeFall = 1.dp),

    /**
     * A control raised off a card as a small face of its own, such as the round action of a tile that is off: close to
     * it, as small as it is.
     */
    Control(wide = 6.dp, wideAlpha = 0.05f, wideFall = 2.dp, close = 1.5.dp, closeAlpha = 0.05f, closeFall = 0.5.dp),
}

/**
 * The face of a block that holds content rather than a thing that is on or off, such as the rows of Settings, a field
 * or the weather's figures. On the page it lies as quiet as a tile that is off ([Colours.surfaceOff]), set into the
 * page, so that only what is on stands raised there. On a face that floats or is on ([OnSurface]), such as a sheet, it
 * lies on a control's face ([Zuhause.controlFace]), the one face of all a sheet holds, its keys, tabs and sliders too.
 */
@Composable
public fun Modifier.block(shape: Shape): Modifier {
    val face = if (Zuhause.isOnSurface) Zuhause.controlFace else Zuhause.colours.surfaceOff
    return face(face, shape)
}

/**
 * Clips what it holds to its bounds, and the room a shadow takes around them: the shadows of the raised faces in it
 * stay whole, while what lies further out, such as the cards a grid cut short hides, is neither drawn nor touched. The
 * element lies over that room, as the shadows do, without taking it up in the layout. Where [softFrom] says, in pixels
 * down from the element's top, what it holds is not cut off at the clip's edge, as what grows into sight is not: it
 * fades from there into [ground], the page it lies on, down to the element's foot, and under that it is not drawn.
 * [softShown] eases that in, from none (0) to whole (1). Where [softFrom] says null, it is cut off plainly.
 */
public fun Modifier.clipToShadows(
    ground: Color = Color.Transparent,
    softFrom: () -> Float? = { null },
    softShown: () -> Float = { 1f },
): Modifier =
    overhang(SHADOW_ROOM)
        .clipToBounds()
        .drawWithContent {
            drawContent()
            val room = SHADOW_ROOM.toPx()
            val from = softFrom()?.let { it + room } ?: return@drawWithContent
            if (from >= size.height) return@drawWithContent
            val cover = ground.copy(alpha = ground.alpha * softShown().coerceIn(0f, 1f))
            val foot = size.height - room
            if (from < foot) {
                inset(left = 0f, top = from, right = 0f, bottom = room) {
                    drawRect(softEdge(cover, isWholeAtFoot = true))
                }
            }
            inset(left = 0f, top = maxOf(from, foot), right = 0f, bottom = 0f) { drawRect(cover) }
        }.padding(SHADOW_ROOM)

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

/**
 * The lift of a sheet over the screens in the light theme: a soft shadow, wide and low, as under something held above
 * them, cast by the whole of its [shape] and falling only around it, on the screens. It never darkens what lies inside
 * that shape, so a face there that is all but clear, as the card behind a sheet is, shows the screens through it, not
 * the shadow. In the dark theme the sheet's tone alone sets it off. Something lifted only for a while, such as a page
 * a pull takes down, casts it only while [isHeld], which is asked as it draws.
 */
@Composable
public fun Modifier.held(shape: Shape, isHeld: () -> Boolean = { true }): Modifier {
    val colours = Zuhause.colours
    if (colours.isDark) return this
    val shadows = LocalGraphicsContext.current.shadowContext
    val shadow = Shadow(radius = 32.dp, color = colours.shadow.copy(alpha = HELD), offset = DpOffset(0.dp, 12.dp))
    val painter = remember(shadows, shape, shadow) { shadows.createDropShadowPainter(shape, shadow) }
    return drawWithCache {
        val outline = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }
        onDrawBehind { if (isHeld()) clipPath(outline, ClipOp.Difference) { with(painter) { draw(size) } } }
    }
}

private const val HELD = 0.14f

/**
 * The floating shadow under a card that is being moved, in the card's [shape]: it fades in while [isLifted] and out
 * once the card is set down. The card keeps its size.
 */
@Composable
public fun Modifier.lifted(isLifted: Boolean, shape: Shape): Modifier {
    val lift by animateFloatAsState(if (isLifted) 1f else 0f, Motion.fade(), label = "lift")
    if (lift == 0f) return this
    val colours = Zuhause.colours
    val shadow =
        Shadow(
            radius = 24.dp,
            color = colours.shadow.copy(alpha = if (colours.isDark) LIFTED_DARK else LIFTED_LIGHT),
            offset = DpOffset(x = 0.dp, y = 8.dp),
            alpha = lift,
        )
    return dropShadow(shape = shape, shadow = shadow)
}

private const val LIFTED_LIGHT = 0.14f
private const val LIFTED_DARK = 0.5f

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

/**
 * A tap target that dims a little while pressed and brightens again when let go. The dimming is the only indication:
 * there is no ripple and no zoom in this kit. A control in the accent does not dim ([isDimmed]): it takes the accent's
 * pressed shade instead, by the presses of [interactions]. Where a long press does something of its own ([onLongTap]),
 * such as opening the sheet of a card whose tap switches, TalkBack offers it by [longLabel].
 */
@Composable
public fun Modifier.tappable(
    onTap: () -> Unit,
    role: Role = Role.Button,
    label: String? = null,
    isEnabled: Boolean = true,
    interactions: MutableInteractionSource? = null,
    isDimmed: Boolean = true,
    onLongTap: (() -> Unit)? = null,
    longLabel: String? = null,
): Modifier {
    val own = remember { MutableInteractionSource() }
    val source = interactions ?: own
    val isPressed by source.collectIsPressedAsState()
    val shown by animateFloatAsState(
        targetValue = if (isPressed && isDimmed) Motion.pressDim else 1f,
        animationSpec = Motion.dim(),
        label = "press",
    )
    val dimmed = graphicsLayer { alpha = shown }
    return if (onLongTap == null) {
        dimmed.clickable(
            interactionSource = source,
            indication = null,
            enabled = isEnabled,
            onClickLabel = label,
            role = role,
            onClick = onTap,
        )
    } else {
        dimmed.combinedClickable(
            interactionSource = source,
            indication = null,
            enabled = isEnabled,
            onClickLabel = label,
            role = role,
            onLongClickLabel = longLabel,
            onLongClick = onLongTap,
            onClick = onTap,
        )
    }
}

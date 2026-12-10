package io.github.hazymorning.zuhause.design.control

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Colours
import io.github.hazymorning.zuhause.design.theme.FixedColours
import io.github.hazymorning.zuhause.design.theme.Lift
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.face
import io.github.hazymorning.zuhause.design.theme.raisedShadow
import io.github.hazymorning.zuhause.design.theme.roundOf
import io.github.hazymorning.zuhause.design.theme.rounded
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * A button that holds one glyph: a square [size] wide with a control's corners ([Radii.control]), no more of them than
 * a third of its side ([rounded]), so that it is never a disc; at least 48 dp to touch (Compose widens small targets).
 * Its glyph takes the size that goes with the button's ([glyphSize]) unless [glyph] is given its own, as a key without
 * a face has. With [isPending] a thin ring turns around it, its corners parallel to the button's, while the home has
 * not confirmed the tap yet. Without [onTap] it only shows a state in its [tone], such as a room's power while all in
 * the room is off, and takes no tap.
 */
@Composable
public fun RoundButton(
    glyph: Glyph,
    description: String,
    onTap: (() -> Unit)?,
    modifier: Modifier = Modifier,
    tone: RoundTone = RoundTone.Off,
    size: Dp = Sizes.action,
    isPending: Boolean = false,
    isEnabled: Boolean = true,
    state: String? = null,
    glyphSize: Dp = glyphSize(size),
) {
    val colours = Zuhause.colours
    val interactions = remember { MutableInteractionSource() }
    val isPressed by interactions.collectIsPressedAsState()
    val isAccent = tone == RoundTone.On
    val face = if (isAccent && isPressed) colours.accentPressed else disc(tone, colours, Zuhause.controlFace)
    val disc by animateColorAsState(face, if (isPressed) Motion.dim() else Motion.state(), label = "disc")
    val content by animateColorAsState(content(tone, colours), Motion.state(), label = "content")
    // A button that does nothing now lies flat.
    val raise = raiseOf(tone.takeIf { isEnabled })
    val ring = if (isAccent) colours.accent else colours.textSecondary
    val tap =
        onTap?.let {
            Modifier.tappable(onTap = it, isEnabled = isEnabled, interactions = interactions, isDimmed = !isAccent)
        }
    Box(
        modifier =
        modifier
            .size(size)
            .pendingRing(isPending = isPending, colour = ring, corner = Radii.control)
            // The shadow lies outside the press, so that it stays whole while the face dims.
            .raisedShadow(raise = raise, shape = ButtonShape, lift = Lift.Control)
            .then(tap ?: Modifier)
            .alpha(if (isEnabled) 1f else Alphas.disabled)
            .face(disc, ButtonShape)
            .semantics {
                contentDescription = description
                if (state != null) stateDescription = state
            },
        contentAlignment = Alignment.Center,
    ) {
        // A glyph that changes, such as play to pause, crossfades.
        Crossfade(targetState = glyph, animationSpec = Motion.fade(), label = "glyph") { shown ->
            GlyphIcon(glyph = shown, tint = content, size = glyphSize)
        }
    }
}

// The glyph a button of [size] holds: a player's large one a tab's, a key's the icon of a tile, a head's button its
// own, any smaller the small one.
private fun glyphSize(size: Dp): Dp =
    when {
        size >= Sizes.playerPlay -> Sizes.iconNavigation
        size > Sizes.headerButton -> Sizes.icon
        size == Sizes.headerButton -> Sizes.iconHeader
        else -> Sizes.iconSmall
    }

// The face of [tone], where a control's face lies on [control].
internal fun disc(tone: RoundTone, colours: Colours, control: Color): Color =
    when (tone) {
        RoundTone.On -> colours.accent
        RoundTone.Off, RoundTone.Quiet -> control
        RoundTone.Raised -> colours.surfaceOn
        RoundTone.OnFace -> colours.controlOnSurface
        RoundTone.PhotoDark -> FixedColours.photoControlDark
        RoundTone.Clear, RoundTone.Faint -> Color.Transparent
    }

private fun content(tone: RoundTone, colours: Colours): Color =
    when (tone) {
        RoundTone.On -> colours.onAccent
        RoundTone.Off -> colours.textSecondary
        RoundTone.Quiet, RoundTone.Raised, RoundTone.OnFace, RoundTone.Clear -> colours.textPrimary
        RoundTone.PhotoDark -> FixedColours.onPhoto
        RoundTone.Faint -> colours.textTertiary
    }

// How far a control in [tone] stands raised, from flat (0) to raised off its card (1, [RoundTone.Raised]), as
// softly as its tone turns; one without a tone lies flat.
@Composable
internal fun raiseOf(tone: RoundTone?): Float {
    val raise by animateFloatAsState(if (tone == RoundTone.Raised) 1f else 0f, Motion.state(), label = "raise")
    return raise
}

/**
 * A short arc that turns around the element while [isPending], along an outline a little outside it, whose corners are
 * as much rounder than the element's [corner], as the element takes it ([roundOf]), as it stands off it, so that the
 * two run parallel.
 */
@Composable
internal fun Modifier.pendingRing(isPending: Boolean, colour: Color, corner: Dp): Modifier {
    if (!isPending) return this
    val turn by rememberInfiniteTransition(label = "pending").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(Motion.pendingTurn, easing = LinearEasing), RepeatMode.Restart),
        label = "turn",
    )
    return drawWithCache {
        val inset = Sizes.pendingRingInset.toPx()
        val around = Rect(left = -inset, top = -inset, right = size.width + inset, bottom = size.height + inset)
        val round = roundOf(corner.toPx(), size.minDimension) + inset
        val outline = Path().apply { addRoundRect(RoundRect(around, CornerRadius(round))) }
        val measure = PathMeasure().apply { setPath(outline, forceClosed = true) }
        val length = measure.length
        val arc = Path()
        val stroke = Stroke(width = Sizes.pendingRing.toPx(), cap = StrokeCap.Round)
        onDrawWithContent {
            drawContent()
            val from = turn * length
            val to = from + length * PENDING_SHARE
            arc.rewind()
            measure.getSegment(from, minOf(to, length), arc, startWithMoveTo = true)
            if (to > length) measure.getSegment(0f, to - length, arc, startWithMoveTo = true)
            drawPath(path = arc, color = colour, style = stroke)
        }
    }
}

// The shape of every button that holds a glyph.
private val ButtonShape: Shape
    @Composable @ReadOnlyComposable
    get() = rounded(Radii.control)

private const val PENDING_SHARE = 0.25f

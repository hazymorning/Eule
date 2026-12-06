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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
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
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.face
import io.github.hazymorning.zuhause.design.theme.raisedBy
import io.github.hazymorning.zuhause.design.theme.raisedShadow
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * A round button: [size] visible, at least 48 dp to touch (Compose widens small targets). With
 * [isPending] a thin ring turns around it while the home has not confirmed the tap yet. Without [onTap] it only shows
 * a state in its [tone], such as a room's power while all in the room is off, and takes no tap.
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
            .pendingRing(isPending = isPending, colour = ring)
            // The shadow lies outside the press, so that it stays whole while the face dims.
            .raisedShadow(raise = raise, shape = CircleShape, lift = Lift.Control)
            .then(tap ?: Modifier)
            .alpha(if (isEnabled) 1f else Alphas.disabled)
            .face(disc, CircleShape)
            .semantics {
                contentDescription = description
                if (state != null) stateDescription = state
            },
        contentAlignment = Alignment.Center,
    ) {
        // A glyph that changes, such as play to pause, crossfades.
        Crossfade(targetState = glyph, animationSpec = Motion.fade(), label = "glyph") { shown ->
            GlyphIcon(glyph = shown, tint = content, size = glyphSize(size))
        }
    }
}

// The glyph a disc of [size] holds: a player's large disc a tab's, a key's the icon of a tile, a head's button its own,
// any smaller the small one.
private fun glyphSize(size: Dp): Dp =
    when {
        size >= Sizes.playerPlay -> Sizes.iconNavigation
        size > Sizes.headerButton -> Sizes.icon
        size == Sizes.headerButton -> Sizes.iconHeader
        else -> Sizes.iconSmall
    }

// The disc of [tone], where a control's disc lies on [control].
internal fun disc(tone: RoundTone, colours: Colours, control: Color): Color =
    when (tone) {
        RoundTone.On -> colours.accent
        RoundTone.Off, RoundTone.Quiet -> control
        RoundTone.Raised -> colours.surfaceOn
        RoundTone.OnFace -> colours.controlOnSurface
        RoundTone.PhotoDark -> FixedColours.photoControlDark
        RoundTone.Inverted -> colours.textPrimary
        RoundTone.Clear, RoundTone.Faint -> Color.Transparent
    }

private fun content(tone: RoundTone, colours: Colours): Color =
    when (tone) {
        RoundTone.On -> colours.onAccent
        RoundTone.Off -> colours.textSecondary
        RoundTone.Quiet, RoundTone.Raised, RoundTone.OnFace, RoundTone.Clear -> colours.textPrimary
        RoundTone.PhotoDark -> FixedColours.onPhoto
        RoundTone.Faint -> colours.textTertiary
        RoundTone.Inverted -> colours.bg
    }

// How far a round control in [tone] stands raised, from flat (0) to raised off its card (1, [RoundTone.Raised]), as
// softly as its tone turns; one without a tone lies flat.
@Composable
internal fun raiseOf(tone: RoundTone?): Float {
    val raise by animateFloatAsState(if (tone == RoundTone.Raised) 1f else 0f, Motion.state(), label = "raise")
    return raise
}

/** A short arc that turns around the element while [isPending], along its outline, such as around a disc. */
@Composable
internal fun Modifier.pendingRing(isPending: Boolean, colour: Color): Modifier {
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
        val outline = Path().apply { addRoundRect(RoundRect(around, CornerRadius(around.minDimension / 2))) }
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

/**
 * A button without a disc after a card's round action, at the end of its top line, such as a player's next after its
 * play: only the action carries a disc, so what follows it is its glyph alone. It is as large to the touch as the
 * action ([size]), and its glyph ends on the line the card's content ends on, where a disc would end, the touch
 * reaching past it.
 */
@Composable
public fun TrailingButton(
    glyph: Glyph,
    description: String,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    tone: RoundTone = RoundTone.Clear,
    size: Dp = Sizes.action,
) {
    RoundButton(
        glyph = glyph,
        description = description,
        onTap = onTap,
        modifier = modifier.offset(x = (size - glyphSize(size)) / 2),
        tone = tone,
        size = size,
    )
}

/** One of two buttons that share a capsule ([ButtonPair]): its [glyph], what it does, and whether it does it now. */
@Immutable
public class PairedButton(
    public val glyph: Glyph,
    public val description: String,
    public val isEnabled: Boolean = true,
    public val onTap: () -> Unit,
)

/**
 * Two buttons that do the same kind of thing on one face, such as a thermostat's minus and plus or a blind's Open and
 * Close, where another card has its round action: a capsule as tall as that action ([size]) in [tone], each half a
 * button of its own, as wide as tall. One face for the two reads calmer than two discs side by side.
 */
@Composable
public fun ButtonPair(
    start: PairedButton,
    end: PairedButton,
    modifier: Modifier = Modifier,
    tone: RoundTone = RoundTone.Quiet,
    size: Dp = Sizes.action,
) {
    val colours = Zuhause.colours
    val face by animateColorAsState(disc(tone, colours, Zuhause.controlFace), Motion.state(), label = "face")
    val content by animateColorAsState(content(tone, colours), Motion.state(), label = "content")
    val raise = raiseOf(tone)
    Row(
        modifier = modifier.height(size).raisedBy(raise = raise, face = face, shape = CircleShape, lift = Lift.Control),
    ) {
        listOf(start, end).forEach { button ->
            Box(
                modifier =
                Modifier
                    .size(size)
                    .tappable(onTap = button.onTap, isEnabled = button.isEnabled)
                    .alpha(if (button.isEnabled) 1f else Alphas.disabled)
                    .semantics { contentDescription = button.description },
                contentAlignment = Alignment.Center,
            ) {
                Crossfade(targetState = button.glyph, animationSpec = Motion.fade(), label = "glyph") { shown ->
                    GlyphIcon(glyph = shown, tint = content, size = glyphSize(size))
                }
            }
        }
    }
}

private const val PENDING_SHARE = 0.25f

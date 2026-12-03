package io.github.hazymorning.zuhause.design.control

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Colours
import io.github.hazymorning.zuhause.design.theme.FixedColours
import io.github.hazymorning.zuhause.design.theme.Palette
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Zuhause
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
    val disc by animateColorAsState(disc(tone, colours), Motion.state(), label = "disc")
    val content by animateColorAsState(content(tone, colours), Motion.state(), label = "content")
    val ring = if (tone == RoundTone.On) colours.accent else colours.inkSecondary
    Box(
        modifier =
        modifier
            .size(size)
            .pendingRing(isPending = isPending, colour = ring)
            .then(if (onTap != null) Modifier.tappable(onTap = onTap, isEnabled = isEnabled) else Modifier)
            .alpha(if (isEnabled) 1f else Alphas.disabled)
            .background(color = disc, shape = CircleShape)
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

// The glyph a disc of [size] holds: a key's the icon of a tile, a head's button its own, any smaller the small one.
private fun glyphSize(size: Dp): Dp =
    when {
        size > Sizes.headerButton -> Sizes.icon
        size == Sizes.headerButton -> Sizes.iconHeader
        else -> Sizes.iconSmall
    }

private fun disc(tone: RoundTone, colours: Colours): Color =
    when (tone) {
        RoundTone.On -> colours.accent
        RoundTone.Off -> colours.control
        RoundTone.Raised -> colours.controlRaised
        RoundTone.Quiet -> colours.fill
        RoundTone.Soft -> colours.accentSoft
        RoundTone.Warning -> colours.warning
        RoundTone.Photo -> FixedColours.photoControl
        RoundTone.PhotoOn -> FixedColours.onPhoto
        RoundTone.Inverted -> colours.ink
        RoundTone.Clear, RoundTone.Faint -> Color.Transparent
    }

private fun content(tone: RoundTone, colours: Colours): Color =
    when (tone) {
        RoundTone.On -> colours.onAccent
        RoundTone.Off -> colours.inkTertiary
        RoundTone.Raised, RoundTone.Quiet, RoundTone.Clear -> colours.ink
        RoundTone.Soft -> colours.accent
        RoundTone.Warning -> colours.onWarning
        RoundTone.Photo -> FixedColours.onPhoto
        RoundTone.PhotoOn -> Palette.inkLight
        RoundTone.Faint -> colours.inkTertiary
        RoundTone.Inverted -> colours.canvas
    }

/** A short arc that turns around the element while [isPending]. */
@Composable
internal fun Modifier.pendingRing(isPending: Boolean, colour: Color): Modifier {
    if (!isPending) return this
    val turn by rememberInfiniteTransition(label = "pending").animateFloat(
        initialValue = 0f,
        targetValue = FULL_TURN,
        animationSpec = infiniteRepeatable(tween(Motion.pendingTurn, easing = LinearEasing), RepeatMode.Restart),
        label = "turn",
    )
    return drawWithContent {
        drawContent()
        val inset = Sizes.pendingRingInset.toPx()
        val stroke = Sizes.pendingRing.toPx()
        rotate(turn) {
            drawArc(
                color = colour,
                startAngle = 0f,
                sweepAngle = PENDING_SWEEP,
                useCenter = false,
                topLeft = Offset(x = -inset, y = -inset),
                size = Size(width = size.width + 2 * inset, height = size.height + 2 * inset),
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
    }
}

private const val FULL_TURN = 360f
private const val PENDING_SWEEP = 90f

package io.github.hazymorning.zuhause.design.media

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.RoundShape
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.tappable

/** How far what plays has come, as a share of its length ([fraction]), and in words for TalkBack ([description]). */
@Immutable
public class PlayProgress(public val fraction: Float, public val description: String)

/**
 * Play or pause, the one round key of every player, the same wherever music plays: the player bar, a speaker's row, a
 * player's card, its sheet and the music screen, [size] across, a sheet's button unless given. Pause on the accent
 * while it plays, play in the first ink on a control's face while it waits, as every key that switches. Where what
 * plays tells how long it is and where it stands ([progress]), a ring around the key tells how far it has come, a gap
 * off its edge, instead of a rail of its own: it fills from the top round to the right, in the accent while it plays
 * and in the third ink while it waits, on the track's tone. While the home has not confirmed ([isPending]), a short arc
 * turns around it.
 */
@Composable
public fun PlayPause(
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = Sizes.button,
    isPending: Boolean = false,
    progress: PlayProgress? = null,
) {
    val colours = Zuhause.colours
    val interactions = remember { MutableInteractionSource() }
    val isPressed by interactions.collectIsPressedAsState()
    val face by animateColorAsState(
        when {
            isPlaying && isPressed -> colours.accentPressed
            isPlaying -> colours.accent
            else -> Zuhause.controlFace
        },
        if (isPressed) Motion.dim() else Motion.state(),
        label = "face",
    )
    val ink by animateColorAsState(if (isPlaying) colours.onAccent else colours.textPrimary, Motion.state(), label = "ink")
    val ring by animateColorAsState(
        if (isPlaying) colours.accent else colours.textTertiary,
        Motion.state(),
        label = "ring",
    )
    val glyph = if (isPlaying) Glyph.Pause else Glyph.Play
    val description = stringResource(if (isPlaying) R.string.control_pause else R.string.control_play)
    val around = if (progress != null) (Sizes.progressRing + Sizes.progressRingGap) * 2 else 0.dp
    Box(
        modifier =
        modifier
            .size(size + around)
            .progressRing(progress = progress, colour = ring, track = colours.track)
            .pendingArc(isPending = isPending, colour = ring, hasRing = progress != null),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
            Modifier
                .size(size)
                .tappable(onTap = onPlayPause, interactions = interactions, isDimmed = !isPlaying)
                .background(face, RoundShape)
                .semantics {
                    contentDescription = description
                    if (progress != null) stateDescription = progress.description
                },
            contentAlignment = Alignment.Center,
        ) {
            Crossfade(targetState = glyph, animationSpec = Motion.fade(), label = "glyph") { shown ->
                GlyphIcon(glyph = shown, tint = ink, size = glyphSize(size))
            }
        }
    }
}

// The glyph of play as large as its key: a player's own the largest, a row's the smallest.
private fun glyphSize(size: Dp): Dp =
    when {
        size >= Sizes.playerPlay -> Sizes.iconNavigation
        size > Sizes.headerButton -> Sizes.icon
        else -> Sizes.iconSmall
    }

// The ring of how far what plays has come, along the edge of what it is drawn on: the track's tone all round, and
// over it from the top, round to the right, the share that has played.
private fun Modifier.progressRing(progress: PlayProgress?, colour: Color, track: Color): Modifier {
    if (progress == null) return this
    return drawWithContent {
        drawContent()
        val stroke = Sizes.progressRing.toPx()
        val (topLeft, circle) = ringBounds(stroke)
        drawArc(
            color = track,
            startAngle = 0f,
            sweepAngle = FULL,
            useCenter = false,
            topLeft = topLeft,
            size = circle,
            style = Stroke(width = stroke),
        )
        val sweep = FULL * progress.fraction.coerceIn(minimumValue = 0f, maximumValue = 1f)
        if (sweep > 0f) {
            drawArc(
                color = colour,
                startAngle = TOP,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = circle,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
    }
}

// A short arc turning around play while the home has not confirmed: on the ring where it has one, else a little off
// its edge, as around every key.
@Composable
private fun Modifier.pendingArc(isPending: Boolean, colour: Color, hasRing: Boolean): Modifier {
    if (!isPending) return this
    val turn by rememberInfiniteTransition(label = "pending").animateFloat(
        initialValue = 0f,
        targetValue = FULL,
        animationSpec = infiniteRepeatable(tween(Motion.pendingTurn, easing = LinearEasing), RepeatMode.Restart),
        label = "turn",
    )
    return drawWithContent {
        drawContent()
        val stroke = Sizes.pendingRing.toPx()
        val out = if (hasRing) 0f else Sizes.pendingRingInset.toPx()
        val (topLeft, circle) = ringBounds(stroke, out = out)
        drawArc(
            color = colour,
            startAngle = TOP + turn,
            sweepAngle = FULL * PENDING_SHARE,
            useCenter = false,
            topLeft = topLeft,
            size = circle,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
    }
}

// Where a ring [stroke] wide runs along the edge of what it is drawn on, [out] past it: its corner and its size.
private fun DrawScope.ringBounds(stroke: Float, out: Float = 0f): Pair<Offset, Size> {
    val inset = stroke / 2 - out
    val side = size.minDimension - inset * 2
    return Offset((size.width - side) / 2, (size.height - side) / 2) to Size(side, side)
}

// A whole turn, where a ring starts, at the top, and how much of it the pending arc takes.
private const val FULL = 360f
private const val TOP = -90f
private const val PENDING_SHARE = 0.25f

package io.github.hazymorning.zuhause.design.media

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.min
import io.github.hazymorning.zuhause.design.card.CardAction
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.coverWash

/**
 * The page of a player that fills the screen: the canvas, tinted softly at its head by the colour its cover is about
 * ([seed]) and fading into the canvas again below, so the page is the music's without leaving the app's. Without a
 * seed, as for a cover with no colour to speak of, it is the canvas alone. The tint follows a new cover softly.
 */
@Composable
public fun Modifier.playerWash(seed: Color?): Modifier {
    val colours = Zuhause.colours
    val wash by animateColorAsState(
        targetValue = seed?.let { coverWash(it, colours.isDark) } ?: colours.bg,
        animationSpec = Motion.weather(),
        label = "wash",
    )
    return background(colours.bg).drawBehind {
        drawRect(brush = Brush.verticalGradient(listOf(wash, colours.bg), endY = size.height * WASH_REACH))
    }
}

/**
 * The cover of what plays, at the head of its player: square, as large as the room it is given, its corners a
 * surface's ([Radii.card]), a card's on the page and half a sheet's in a sheet, its edges the player's, playing or
 * paused. A new cover fades in. Without one, a quiet face with [glyph], a note or a TV, large enough to read as the
 * face's own.
 */
@Composable
public fun PlayerCover(cover: ImageBitmap?, modifier: Modifier = Modifier, glyph: Glyph = Glyph.Music) {
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        Artwork(
            cover = cover,
            size = min(maxWidth, maxHeight),
            radius = Radii.card,
            glyph = glyph,
            glyphSize = Sizes.coverGlyph,
        )
    }
}

/**
 * A player's transport, in the middle under what plays: play or pause on its large round key ([PlayPause]), as on the
 * player bar, with how far what plays has come in the ring around it ([progress]), between the steps back and on,
 * which stand without a face and only where the player can take them ([onPrevious], [onNext]): a track back and on, or
 * on a TV the arrows left and right ([steps]). With [isPending] an arc turns around play. On Music's page play is the
 * large key ([Sizes.playerPlay]) over smaller steps; on a sheet every key is as tall as every control there ([size],
 * [stepSize]), with the sheet's one gap between them ([gap]).
 */
@Composable
public fun PlayerTransport(
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onPrevious: (() -> Unit)?,
    onNext: (() -> Unit)?,
    modifier: Modifier = Modifier,
    steps: PlayerSteps = PlayerSteps.Tracks,
    isPending: Boolean = false,
    progress: PlayProgress? = null,
    size: Dp = Sizes.playerPlay,
    stepSize: Dp = Sizes.playerStep,
    gap: Dp = Spacing.group,
) {
    val (previous, next) = stepActions(steps = steps, onPrevious = onPrevious, onNext = onNext)
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
    ) {
        previous?.let { Step(it, stepSize) }
        PlayPause(
            isPlaying = isPlaying,
            onPlayPause = onPlayPause,
            size = size,
            isPending = isPending,
            progress = progress,
        )
        next?.let { Step(it, stepSize) }
    }
}

@Composable
private fun Step(step: CardAction.Tap, size: Dp) {
    RoundButton(
        glyph = step.glyph,
        description = step.description,
        onTap = step.onTap,
        tone = RoundTone.Clear,
        size = size,
    )
}

// How far down the page the tint of its head reaches before it has faded into the canvas.
private const val WASH_REACH = 0.7f

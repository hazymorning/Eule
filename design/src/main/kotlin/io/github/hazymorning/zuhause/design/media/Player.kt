package io.github.hazymorning.zuhause.design.media

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.min
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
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
 * The cover of what plays, at the head of its player: square, as large as the room it is given, its corners a card's.
 * It rests a little smaller while the music is paused ([isPlaying]) and comes forward as it plays; a new cover fades
 * in. Without one, a quiet face with a note.
 */
@Composable
public fun PlayerCover(cover: ImageBitmap?, isPlaying: Boolean, modifier: Modifier = Modifier) {
    val scale by animateFloatAsState(if (isPlaying) 1f else PAUSED_SCALE, Motion.state(), label = "cover")
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val side = min(maxWidth, maxHeight)
        Box(
            Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        ) {
            Artwork(cover = cover, size = side, radius = Radii.card, glyph = Sizes.stateIcon)
        }
    }
}

/**
 * How far what plays has come, under its name: a thin rail filled as far as [fraction] (0 to 1), with the time gone
 * ([elapsed]) under its start and the time the whole takes ([total]) under its end. It only tells: it has no thumb and
 * takes no touch, so that nothing meant for the volume under it moves the music. TalkBack reads [description].
 */
@Composable
public fun PlayerProgress(
    fraction: Float,
    elapsed: String,
    total: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    val colours = Zuhause.colours
    Column(
        modifier = modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(Sizes.track)
                .clip(CircleShape)
                .background(colours.track)
                .drawBehind {
                    drawRect(
                        color = colours.textSecondary,
                        size = Size(width = size.width * fraction.coerceIn(0f, 1f), height = size.height),
                    )
                },
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = elapsed, style = Zuhause.type.label, colour = colours.textSecondary, maxLines = 1)
            Text(text = total, style = Zuhause.type.label, colour = colours.textSecondary, maxLines = 1)
        }
    }
}

/**
 * A player's transport, in the middle under what plays: play or pause on a large disc in the accent, which the player
 * takes from its cover, between previous and next, which stand without a disc and only where the player can skip
 * ([onPrevious], [onNext]). With [isPending] the ring turns around the disc.
 */
@Composable
public fun PlayerTransport(
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onPrevious: (() -> Unit)?,
    onNext: (() -> Unit)?,
    modifier: Modifier = Modifier,
    isPending: Boolean = false,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xxxl, Alignment.CenterHorizontally),
    ) {
        if (onPrevious != null) {
            RoundButton(
                glyph = Glyph.Previous,
                description = stringResource(R.string.control_previous),
                onTap = onPrevious,
                tone = RoundTone.Clear,
                size = Sizes.stepper,
            )
        }
        RoundButton(
            glyph = if (isPlaying) Glyph.Pause else Glyph.Play,
            description = stringResource(if (isPlaying) R.string.control_pause else R.string.control_play),
            onTap = onPlayPause,
            tone = RoundTone.On,
            size = Sizes.playerPlay,
            isPending = isPending,
        )
        if (onNext != null) {
            RoundButton(
                glyph = Glyph.Next,
                description = stringResource(R.string.control_next),
                onTap = onNext,
                tone = RoundTone.Clear,
                size = Sizes.stepper,
            )
        }
    }
}

// How far down the page the tint of its head reaches before it has faded into the canvas.
private const val WASH_REACH = 0.7f

// How much smaller a cover rests while its music is paused.
private const val PAUSED_SCALE = 0.9f

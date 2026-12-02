package io.github.hazymorning.zuhause.design.media

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.floatingShadow
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * The player that floats 8 dp above the bottom navigation while something plays: cover, [title],
 * [detail], play or pause and hide. A tap opens the speaker's sheet. [progress] is how far the track
 * has played, 0 to 1, read as the bar draws: a thin line along its foot shows it.
 */
@Composable
public fun NowPlayingBar(
    title: String,
    detail: String,
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onHide: () -> Unit,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    cover: ImageBitmap? = null,
    progress: (() -> Float)? = null,
) {
    val colours = Zuhause.colours
    val shape = RoundedCornerShape(Radii.card)
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .tappable(onTap = onTap)
            .dropShadow(shape, floatingShadow(colours))
            .background(colours.bar, shape)
            .border(Sizes.hairline, colours.rim, shape)
            .playedLine(progress, track = colours.divider, played = colours.accent)
            .padding(horizontal = Spacing.nowPlayingHorizontal, vertical = Spacing.nowPlayingVertical),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.grid),
    ) {
        Artwork(cover = cover, size = Sizes.artworkSmall, radius = Radii.artworkSmall)
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = Zuhause.type.name, colour = colours.ink, maxLines = 1)
            Text(text = detail, style = Zuhause.type.small, colour = colours.inkMuted, maxLines = 1)
        }
        PlayPause(isPlaying = isPlaying, onPlayPause = onPlayPause)
        RoundButton(
            glyph = Glyph.Close,
            description = stringResource(R.string.control_hide_player),
            onTap = onHide,
            tone = RoundTone.Clear,
            size = Sizes.transport,
        )
    }
}

private fun Modifier.playedLine(progress: (() -> Float)?, track: Color, played: Color): Modifier =
    if (progress == null) {
        this
    } else {
        drawWithContent {
            drawContent()
            drawPlayed(progress(), track = track, played = played)
        }
    }

// The line inside the bar's foot, its ends clear of the round corners.
private fun DrawScope.drawPlayed(fraction: Float, track: Color, played: Color) {
    val width = Sizes.progressLine.toPx()
    val inset = Radii.card.toPx()
    val y = size.height - Sizes.hairline.toPx() - width / 2
    val start = Offset(x = inset, y = y)
    val end = Offset(x = size.width - inset, y = y)
    drawLine(color = track, start = start, end = end, strokeWidth = width, cap = StrokeCap.Round)
    if (fraction > 0f) {
        val reached = start + (end - start) * fraction.coerceAtMost(maximumValue = 1f)
        drawLine(color = played, start = start, end = reached, strokeWidth = width, cap = StrokeCap.Round)
    }
}

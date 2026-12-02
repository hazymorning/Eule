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
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.ImageBitmap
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
 * [detail], play or pause and hide. A tap opens the speaker's sheet.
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

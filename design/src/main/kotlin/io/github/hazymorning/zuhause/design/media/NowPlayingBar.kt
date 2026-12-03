package io.github.hazymorning.zuhause.design.media

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import io.github.hazymorning.zuhause.design.theme.hairline
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * The player docked on top of the bottom navigation while something plays and the screen does not show it already:
 * cover, [title], [detail], play or pause and hide, on the elevated surface across the screen's width. A tap opens
 * the speaker's sheet.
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
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .background(colours.surfaceElevated)
            .hairline(colours.hairline, isTop = true)
            .tappable(onTap = onTap)
            .padding(start = Spacing.page, end = Spacing.m, top = Spacing.s + Spacing.xxs, bottom = Spacing.s + Spacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Artwork(cover = cover, size = Sizes.coverBar, radius = Radii.cover)
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = Zuhause.type.body, colour = colours.ink, maxLines = 1)
            Text(text = detail, style = Zuhause.type.small, colour = colours.inkSecondary, maxLines = 1)
        }
        PlayPause(isPlaying = isPlaying, onPlayPause = onPlayPause)
        RoundButton(
            glyph = Glyph.Close,
            description = stringResource(R.string.control_hide_player),
            onTap = onHide,
            tone = RoundTone.Faint,
            size = Sizes.button,
        )
    }
}

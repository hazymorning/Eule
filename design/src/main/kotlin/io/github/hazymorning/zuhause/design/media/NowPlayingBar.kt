package io.github.hazymorning.zuhause.design.media

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.OnSurface
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.concentric
import io.github.hazymorning.zuhause.design.theme.tappable
import io.github.hazymorning.zuhause.design.theme.translucentFace

/**
 * The player docked on top of the bottom navigation while something plays and the screen does not show it already:
 * cover, [title], [detail], play or pause and, where [onNext] is given, next, across the screen's width. Its face is a
 * shade off the navigation's, and what scrolls under it shows through it blurred, so that it reads as a layer of its
 * own. Its play button is a disc exactly as tall as the cover, and next stands after it without a disc, its glyph in the
 * middle of a touch as large as the disc. The bar alone keeps the margin at its ends, the page's, past the touch of
 * whatever is last. A tap opens the player.
 */
@Composable
public fun NowPlayingBar(
    title: String,
    detail: String,
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onNext: (() -> Unit)?,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    cover: ImageBitmap? = null,
) {
    val colours = Zuhause.colours
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .translucentFace(tone = colours.dock, opacity = Alphas.dock)
            .tappable(onTap = onTap)
            .padding(horizontal = Spacing.page, vertical = Sizes.navigationInset),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.item),
    ) {
        Artwork(cover = cover, size = Sizes.coverLines, radius = concentric(Radii.cover))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = Zuhause.type.heading, colour = colours.textPrimary, maxLines = 1)
            Text(text = detail, style = Zuhause.type.label, colour = colours.textSecondary, maxLines = 1)
        }
        OnSurface {
            PlayAndNext(isPlaying = isPlaying, onPlayPause = onPlayPause, onNext = onNext)
        }
    }
}

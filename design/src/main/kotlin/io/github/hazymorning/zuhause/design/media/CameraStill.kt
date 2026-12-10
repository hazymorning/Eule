package io.github.hazymorning.zuhause.design.media

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import io.github.hazymorning.zuhause.design.control.pendingRing
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.block
import io.github.hazymorning.zuhause.design.theme.endingOnWords
import io.github.hazymorning.zuhause.design.theme.rounded

/**
 * A camera's [still] across the sheet with [caption] under it, such as the time it was taken or that the camera gives
 * no picture; a new still fades in over the last. Until one has come, a block on the face every block of a sheet lies
 * on ([block]) stands in with the camera glyph, its ring turning while [isLoading]. The caption stands where every
 * text of a sheet stands, on its content line ([Zuhause.indent]) under the picture, whatever it says, and, the sheet's
 * last line, ends on its baseline.
 */
@Composable
public fun CameraStill(
    still: ImageBitmap?,
    description: String,
    modifier: Modifier = Modifier,
    caption: String? = null,
    isLoading: Boolean = false,
) {
    val colours = Zuhause.colours
    val shape = rounded(Radii.card)
    Column(
        modifier = modifier.fillMaxWidth().endingOnWords(),
        verticalArrangement = Arrangement.spacedBy(Spacing.related),
    ) {
        Box(
            modifier =
            Modifier
                .fillMaxWidth()
                .aspectRatio(Sizes.STILL_ASPECT)
                .clip(shape)
                .block(shape),
            contentAlignment = Alignment.Center,
        ) {
            Crossfade(targetState = still, animationSpec = Motion.fade(), label = "still") { shown ->
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (shown == null) {
                        GlyphIcon(
                            glyph = Glyph.Camera,
                            tint = colours.textSecondary,
                            size = Sizes.stateIcon,
                            modifier =
                            Modifier.pendingRing(
                                isPending = isLoading,
                                colour = colours.textSecondary,
                                corner = Radii.mark,
                            ),
                        )
                    } else {
                        Image(
                            bitmap = shown,
                            contentDescription = description,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
        if (caption != null) {
            Text(
                text = caption,
                style = Zuhause.type.body,
                colour = colours.textSecondary,
                modifier = Modifier.padding(horizontal = Zuhause.indent),
            )
        }
    }
}

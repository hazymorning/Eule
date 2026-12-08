package io.github.hazymorning.zuhause.design.media

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import io.github.hazymorning.zuhause.design.control.pendingRing
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.endingOnWords

/**
 * A camera's [still] across the sheet with [caption] under it, such as the time it was taken; a new still fades in
 * over the last. Until one has come, a muted block with the camera glyph stands in, its ring turning while
 * [isLoading]. Where the camera gives no picture ([isMissing]), the caption that says so stands in that block under the
 * glyph, quiet, as a camera that is off is no fault. The caption, the sheet's last line, ends on its baseline.
 */
@Composable
public fun CameraStill(
    still: ImageBitmap?,
    description: String,
    modifier: Modifier = Modifier,
    caption: String? = null,
    isLoading: Boolean = false,
    isMissing: Boolean = false,
) {
    val colours = Zuhause.colours
    val shape = RoundedCornerShape(Zuhause.blockCorner)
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
                .background(colours.surfaceOff),
            contentAlignment = Alignment.Center,
        ) {
            Crossfade(targetState = still, animationSpec = Motion.fade(), label = "still") { shown ->
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (shown == null) {
                        Column(
                            modifier = Modifier.padding(horizontal = Spacing.inset),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(Spacing.related),
                        ) {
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
                            if (isMissing && caption != null) {
                                Text(
                                    text = caption,
                                    style = Zuhause.type.body,
                                    colour = colours.textSecondary,
                                    align = TextAlign.Center,
                                )
                            }
                        }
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
        if (caption != null && !isMissing) {
            Text(text = caption, style = Zuhause.type.body, colour = colours.textSecondary)
        }
    }
}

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import io.github.hazymorning.zuhause.design.theme.concentric
import io.github.hazymorning.zuhause.design.theme.endingOnWords

/**
 * A camera's [still] across the sheet with [caption] under it, such as the time it was taken; a new
 * still fades in over the last. Until one has come, a muted block with the camera glyph stands in, its
 * ring turning while [isLoading]. Where the camera gives no picture ([isMissing]), the caption that says so is in the
 * warning red. The caption, the sheet's last line, ends on its baseline.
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
    val shape = RoundedCornerShape(concentric(Radii.card))
    Column(modifier = modifier.fillMaxWidth().endingOnWords(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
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
                        GlyphIcon(
                            glyph = Glyph.Camera,
                            tint = colours.textSecondary,
                            size = Sizes.stateIcon,
                            modifier = Modifier.pendingRing(isPending = isLoading, colour = colours.textSecondary),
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
            val colour = if (isMissing) colours.warning else colours.textSecondary
            Text(text = caption, style = Zuhause.type.label, colour = colour)
        }
    }
}

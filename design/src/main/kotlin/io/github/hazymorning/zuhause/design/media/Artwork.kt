package io.github.hazymorning.zuhause.design.media

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * A cover; without [cover], a quiet face with [glyph] in the third ink, a note or a TV, as large as [glyphSize]. A new
 * cover fades in.
 */
@Composable
public fun Artwork(
    cover: ImageBitmap?,
    size: Dp,
    radius: Dp,
    glyph: Glyph = Glyph.Music,
    glyphSize: Dp = Sizes.icon,
) {
    val shape = RoundedCornerShape(radius)
    Box(
        modifier =
        Modifier
            .size(size)
            .clip(shape)
            .background(Zuhause.controlFace),
        contentAlignment = Alignment.Center,
    ) {
        Crossfade(targetState = cover, animationSpec = Motion.fade(), label = "cover") { shown ->
            Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
                if (shown != null) {
                    Image(
                        bitmap = shown,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(size),
                    )
                } else {
                    GlyphIcon(glyph = glyph, tint = Zuhause.colours.textTertiary, size = glyphSize)
                }
            }
        }
    }
}

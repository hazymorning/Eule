package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * What scrolls fades out over [Sizes.scrollFade] where it meets what covers the list, instead of being cut off there:
 * below [top], the foot of an opaque head over the list, and above [bottom], the top of the dock or the system's bar
 * at its foot. Under either it is not drawn at all. [topShown] and [bottomShown] ease either fade in, from none (0)
 * to whole (1), for a head that turns opaque only once the list has scrolled, or for a list that lies at its start or
 * its end. A plain alpha mask: no blur and no tint.
 */
public fun Modifier.fadingEdges(
    top: Dp = 0.dp,
    bottom: Dp = 0.dp,
    topShown: () -> Float = { 1f },
    bottomShown: () -> Float = { 1f },
): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val height = size.height
            if (height <= 0f) return@drawWithContent
            val fade = Sizes.scrollFade.toPx()
            val start = top.toPx().coerceIn(0f, height)
            val end = (height - bottom.toPx()).coerceIn(start, height)
            val middle = (start + end) / 2
            val atTop = 1f - topShown().coerceIn(0f, 1f)
            val atBottom = 1f - bottomShown().coerceIn(0f, 1f)
            val mask =
                Brush.verticalGradient(
                    0f to Color.Black,
                    start / height to Color.Black.copy(alpha = atTop),
                    (start + fade).coerceAtMost(middle) / height to Color.Black,
                    (end - fade).coerceAtLeast(middle) / height to Color.Black,
                    end / height to Color.Black.copy(alpha = atBottom),
                    1f to Color.Black.copy(alpha = atBottom),
                )
            drawRect(brush = mask, blendMode = BlendMode.DstIn)
        }

/**
 * What runs sideways to the screen's edges with no face under it, such as the days of the forecast and the line that
 * joins them, fades out over [margin] at either side instead of being cut off at the screen's edge: whole on the
 * page's line, gone at the edge. It fades into [ground], the page it lies on, which is drawn over it there.
 */
public fun Modifier.fadingSides(ground: Color, margin: Dp = Spacing.page): Modifier =
    drawWithContent {
        drawContent()
        val fade = margin.toPx().coerceAtMost(size.width / 2)
        val clear = ground.copy(alpha = 0f)
        drawRect(
            brush = Brush.horizontalGradient(listOf(ground, clear), startX = 0f, endX = fade),
            size = Size(width = fade, height = size.height),
        )
        drawRect(
            brush = Brush.horizontalGradient(listOf(clear, ground), startX = size.width - fade, endX = size.width),
            topLeft = Offset(x = size.width - fade, y = 0f),
            size = Size(width = fade, height = size.height),
        )
    }

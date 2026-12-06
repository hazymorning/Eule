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
 * What scrolls fades out where it meets what covers the list, instead of being cut off there: below [top], the foot
 * of an opaque head over the list, over [topFade], and above [bottom], the top of the dock or the system's bar at its
 * foot, over [Sizes.scrollFade]. Under either it is not drawn at all. [topShown] and [bottomShown] ease either fade
 * in, from none (0) to whole (1), for a head that turns opaque only once the list has scrolled, or for a list that lies
 * at its start or its end. A plain alpha mask, eased as [softEdge] is: no blur and no tint.
 */
public fun Modifier.fadingEdges(
    top: Dp = 0.dp,
    bottom: Dp = 0.dp,
    topShown: () -> Float = { 1f },
    bottomShown: () -> Float = { 1f },
    topFade: Dp = Sizes.scrollFade,
): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val height = size.height
            if (height <= 0f) return@drawWithContent
            val start = top.toPx().coerceIn(0f, height)
            val end = (height - bottom.toPx()).coerceIn(start, height)
            val middle = (start + end) / 2
            val atTop = 1f - topShown().coerceIn(0f, 1f)
            val atBottom = 1f - bottomShown().coerceIn(0f, 1f)
            val down = topFade.toPx().coerceAtMost(middle - start)
            val up = Sizes.scrollFade.toPx().coerceAtMost(end - middle)
            // How much shows [way] along a fade whose far end shows [least].
            fun shown(least: Float, way: Float) = Color.Black.copy(alpha = least + (1 - least) * eased(way))
            val stops =
                buildList {
                    add(0f to Color.Black)
                    for (step in 0..FADE_STEPS) {
                        val way = step / FADE_STEPS.toFloat()
                        add((start + down * way) / height to shown(least = atTop, way = way))
                    }
                    for (step in FADE_STEPS downTo 0) {
                        val way = step / FADE_STEPS.toFloat()
                        add((end - up * way) / height to shown(least = atBottom, way = way))
                    }
                    add(1f to Color.Black.copy(alpha = atBottom))
                }
            drawRect(brush = Brush.verticalGradient(*stops.toTypedArray()), blendMode = BlendMode.DstIn)
        }

/**
 * A soft edge of [colour] for a head to draw under itself, over what scrolls: whole at its top, gone at its foot, and
 * eased in and out on the way, so that neither of its ends shows as a line. The other way up ([isWholeAtFoot]), it is
 * what a foot fades into.
 */
public fun softEdge(colour: Color, isWholeAtFoot: Boolean = false): Brush =
    Brush.verticalGradient(
        *Array(FADE_STEPS + 1) { step ->
            val way = step / FADE_STEPS.toFloat()
            val shown = eased(if (isWholeAtFoot) 1 - way else way)
            way to colour.copy(alpha = colour.alpha * (1 - shown))
        },
    )

// How much of what fades shows [way] along its fade, from none at its start (0) to all at its end (1): slow at either
// end and quickest in the middle.
private fun eased(way: Float): Float = way * way * (3 - 2 * way)

// The steps a fade is drawn in; between two the gradient runs straight, too short a way for the eye to tell.
private const val FADE_STEPS = 8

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

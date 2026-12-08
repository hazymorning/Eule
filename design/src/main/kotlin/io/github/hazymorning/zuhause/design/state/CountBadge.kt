package io.github.hazymorning.zuhause.design.state

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.roundOf
import io.github.hazymorning.zuhause.design.theme.rounded

/**
 * How many there are of something, such as the lights on in a tab or what asks for a look in Home's head: [count] in
 * the accent, on a square with a mark's corners ([Radii.mark]) while it is one figure, as much wider as a second needs,
 * with a gap of the [ground] it lies on around it where it meets what it marks ([badgeGround]). Its figures grow with
 * the font only up to [MOST_FONT_SCALE], so that it stays a badge on what it marks rather than covering it.
 */
@Composable
public fun CountBadge(count: String, ground: Color, modifier: Modifier = Modifier) {
    val colours = Zuhause.colours
    val density = LocalDensity.current
    val capped = Density(density.density, fontScale = minOf(density.fontScale, MOST_FONT_SCALE))
    Box(modifier.badgeGround(ground, corner = Radii.mark)) {
        Box(
            modifier =
            Modifier
                .heightIn(min = Sizes.badgeCount)
                .widthIn(min = Sizes.badgeCount)
                .background(colours.accent, rounded(Radii.mark))
                .padding(horizontal = Sizes.badgeCountSide),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalDensity provides capped) {
                Text(text = count, style = Zuhause.type.small, colour = colours.onAccent)
            }
        }
    }
}

/**
 * The gap of the [ground] a badge lies on, around the badge, so that it stands apart from what it marks: its corners as
 * much rounder than the badge's [corner], as the badge takes it ([roundOf]), as the gap is wide, so that the two run
 * parallel.
 */
internal fun Modifier.badgeGround(ground: Color, corner: Dp): Modifier =
    drawBehind {
        val gap = Sizes.badgeGap.toPx()
        val round = roundOf(corner.toPx(), size.minDimension - gap * 2) + gap
        drawRoundRect(ground, cornerRadius = CornerRadius(round))
    }.padding(Sizes.badgeGap)

// How far a count's figures grow with the phone's font scale.
private const val MOST_FONT_SCALE = 1.3f

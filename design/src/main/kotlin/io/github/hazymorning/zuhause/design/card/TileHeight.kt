package io.github.hazymorning.zuhause.design.card

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.max
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * The height of every tile at the phone's font scale, so that the tiles of a grid are exactly as tall as each other,
 * whatever each shows: [Sizes.tile], or, where the words have grown, the least height that holds a name of one line
 * and its state over the tallest control, a slider under the top line or a thermostat's target. What a tile shows fits
 * this height, never this height what a tile shows.
 */
@Composable
@ReadOnlyComposable
internal fun tileHeight(): Dp {
    val type = Zuhause.type
    with(LocalDensity.current) {
        val words = type.heading.lineHeight.toDp() + Spacing.xs + type.label.lineHeight.toDp() + Spacing.m
        val slider = Sizes.action + Spacing.m + Sizes.thumb
        val target = max(Sizes.action, type.heading.lineHeight.toDp() + type.small.lineHeight.toDp())
        return max(Sizes.tile, Spacing.inset * 2 + words + max(slider, target))
    }
}

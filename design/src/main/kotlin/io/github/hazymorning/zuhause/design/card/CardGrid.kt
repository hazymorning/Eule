package io.github.hazymorning.zuhause.design.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing

/**
 * Cards up to [columns] to a row, the cards of a row as tall as the tallest; fewer to a row when a
 * column would be narrower than [minColumn] at the phone's font scale. [item] draws card [index]
 * with the modifier it is given. The tiles of a row hold their words on one line ([TileSlot]).
 */
@Composable
public fun CardGrid(
    count: Int,
    modifier: Modifier = Modifier,
    columns: Int = 2,
    minColumn: Dp = Sizes.tileColumn,
    item: @Composable (index: Int, modifier: Modifier) -> Unit,
) {
    BoxWithConstraints(modifier = modifier) {
        val fontScale = LocalDensity.current.fontScale
        val fitting =
            (columns downTo 1).first { n -> n == 1 || (maxWidth - Spacing.grid * (n - 1)) / n / fontScale >= minColumn }
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.grid)) {
            for (row in (0 until count).chunked(fitting)) {
                val tiles = remember(row) { row.map { TileSlot() } }
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min).alignedFeet(tiles),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.grid),
                ) {
                    row.forEachIndexed { at, index ->
                        CompositionLocalProvider(LocalTileSlot provides tiles[at]) {
                            item(index, Modifier.weight(1f).fillMaxHeight())
                        }
                    }
                    repeat(fitting - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

// Once the row has measured its tiles, and before it places them, tells them the tallest foot among them.
private fun Modifier.alignedFeet(tiles: List<TileSlot>): Modifier =
    layout { measurable, constraints ->
        val row = measurable.measure(constraints)
        alignFeet(tiles)
        layout(row.width, row.height) { row.place(0, 0) }
    }

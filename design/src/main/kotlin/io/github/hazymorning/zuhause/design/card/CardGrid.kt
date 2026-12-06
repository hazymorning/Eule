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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing

/**
 * Cards up to [columns] to a row, the cards of a row as tall as the tallest; fewer to a row when a
 * column would be narrower than [minColumn] at the phone's font scale. [item] draws card [index]
 * with the modifier it is given.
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
        val fitting = columnsIn(maxWidth, LocalDensity.current.fontScale, most = columns, least = minColumn).perRow
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.item)) {
            for (row in (0 until count).chunked(fitting)) {
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.item),
                ) {
                    row.forEach { index -> item(index, Modifier.weight(1f).fillMaxHeight()) }
                    repeat(fitting - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

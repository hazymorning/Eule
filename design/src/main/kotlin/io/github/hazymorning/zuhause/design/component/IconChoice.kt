package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.Strokes

/**
 * A card's icon to choose (components 8.7): [icons] as 52 dp discs, each in a cell that holds its
 * selection ring, as many cells to a row as fit with `Spacing.s2` between them, spread across the
 * width, the automatic one first; the [selected] one with the selection ring.
 */
@Composable
internal fun IconChoice(
    @DrawableRes icons: List<Int>,
    @DrawableRes selected: Int,
    onChoose: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val cell = Sizes.swatch + (Strokes.selectionGap + Strokes.selection) * 2
        val perRow = ((maxWidth + Spacing.s2) / (cell + Spacing.s2)).toInt().coerceAtLeast(1)
        IconRows(icons = icons, selected = selected, onChoose = onChoose, perRow = perRow, cell = cell)
    }
}

@Composable
private fun IconRows(
    @DrawableRes icons: List<Int>,
    @DrawableRes selected: Int,
    onChoose: (Int) -> Unit,
    perRow: Int,
    cell: Dp,
) {
    val palette = AppTheme.palette
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
        icons.chunked(perRow).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                row.forEach { icon ->
                    val isSelected = icon == selected
                    val ring =
                        Modifier.selectionRing(
                            isSelected = isSelected,
                            colour = palette.selection,
                            gap = palette.surfaceSheet,
                            radius = null,
                        )
                    ChoiceColumn(
                        name = null,
                        isSelected = isSelected,
                        onChoose = { onChoose(icon) },
                        isEnabled = true,
                        width = cell,
                        minHeight = Sizes.swatch,
                        description = stringResource(iconName(icon)),
                    ) {
                        Box(
                            Modifier
                                .size(Sizes.swatch)
                                .then(ring)
                                .drawBehind { drawCircle(palette.surfaceField) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(icon = icon, size = IconSizes.wide, colour = palette.onSurface, description = null)
                        }
                    }
                }
                repeat(perRow - row.size) { Box(Modifier.size(cell)) }
            }
        }
    }
}

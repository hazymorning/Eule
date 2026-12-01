package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing

/**
 * A card's icon to choose (components 8.7): [icons] as 52 dp discs, six to a row, spread across the
 * width, the automatic one first; the [selected] one with the selection ring.
 */
@Composable
internal fun IconChoice(
    @DrawableRes icons: List<Int>,
    @DrawableRes selected: Int,
    onChoose: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = AppTheme.palette
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
        icons.chunked(Counts.iconChoicesPerRow).forEach { row ->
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
                        width = Sizes.swatch,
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
                repeat(Counts.iconChoicesPerRow - row.size) { Box(Modifier.size(Sizes.swatch)) }
            }
        }
    }
}

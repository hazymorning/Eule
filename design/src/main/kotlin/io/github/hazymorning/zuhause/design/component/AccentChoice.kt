package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.palette.Accent
import io.github.hazymorning.zuhause.design.palette.accentSwatch

/**
 * The accent to choose (components 8.13): six swatches, each in its own accent solved against this
 * sheet; one row where six columns fit, else two rows of three, `Spacing.s3` apart. A row whose
 * columns do not fit with the least gap wraps (components 0.7). A choice applies app-wide at once.
 */
@Composable
internal fun AccentChoice(selected: Accent, onChoose: (Accent) -> Unit, modifier: Modifier = Modifier) {
    val palette = AppTheme.palette
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val fitsOneRow = maxWidth >= Sizes.swatchColumn * Accent.entries.size
        val perRow = if (fitsOneRow) Accent.entries.size else Accent.entries.size / 2
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
            Accent.entries.chunked(perRow).forEach { row ->
                SwatchRow {
                    row.forEach { accent ->
                        Swatch(
                            colour = palette.accentSwatch(accent),
                            name = stringResource(accentName(accent)),
                            isSelected = accent == selected,
                            onChoose = { onChoose(accent) },
                        )
                    }
                }
            }
        }
    }
}

private fun accentName(accent: Accent): Int =
    when (accent) {
        Accent.Lamp -> R.string.edit_accent_lamp
        Accent.Moss -> R.string.edit_accent_moss
        Accent.Lagoon -> R.string.edit_accent_lagoon
        Accent.Delft -> R.string.edit_accent_delft
        Accent.Heather -> R.string.edit_accent_heather
        Accent.Graphite -> R.string.edit_accent_graphite
    }

package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles

/** A climate mode (components 8.6): icon over text, lit when it is the selected mode. */
@Composable
internal fun ModeTile(
    text: String,
    @DrawableRes icon: Int,
    isSelected: Boolean,
    onChoose: () -> Unit,
    isEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    ChoiceTile(
        isLit = isSelected,
        onTap = onChoose,
        height = Sizes.choiceTileHeight,
        modifier = modifier,
        isSelected = isSelected,
        isEnabled = isEnabled,
    ) { content ->
        Column(
            Modifier.padding(horizontal = Spacing.s1, vertical = Spacing.s2),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.s1),
        ) {
            Icon(icon = icon, size = scaledIconSize(IconSizes.card), colour = content.icon, description = null)
            AppText(
                text = text,
                style = TextStyles.strong.copy(textAlign = TextAlign.Center),
                colour = content.text,
                maxLines = 2,
            )
        }
    }
}

/**
 * The climate modes in one row of equal tiles, gap `Spacing.s2`; where a name would break inside a
 * word (German "Automatisch" on a small phone, large font), two to a row, or one.
 */
@Composable
internal fun ModeTiles(
    modes: List<ClimateMode>,
    names: List<String>,
    selected: ClimateMode?,
    onChoose: (ClimateMode) -> Unit,
    isEnabled: Boolean,
) {
    TileGrid(columns = columnsAtScale(normal = modes.size, large = 2), gap = Spacing.s2) {
        modes.forEachIndexed { index, mode ->
            ModeTile(
                text = names[index],
                icon = modeIcon(mode),
                isSelected = mode == selected,
                onChoose = { onChoose(mode) },
                isEnabled = isEnabled,
            )
        }
    }
}

/** The icon of a climate mode. */
internal fun modeIcon(mode: ClimateMode): Int =
    when (mode) {
        ClimateMode.Heat -> R.drawable.icon_heating
        ClimateMode.Cool -> R.drawable.icon_cooling
        ClimateMode.Auto -> R.drawable.icon_mode_auto
        ClimateMode.Off -> R.drawable.icon_mode_off
    }

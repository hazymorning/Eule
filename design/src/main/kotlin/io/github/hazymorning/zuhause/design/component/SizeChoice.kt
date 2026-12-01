package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles

/**
 * A card's size as card-shaped choices (components 8.8): one tile per size in [sizes], each with a
 * silhouette of the size over its name; the [selected] one is lit.
 */
@Composable
internal fun SizeChoice(
    sizes: List<CardSize>,
    selected: CardSize,
    onChoose: (CardSize) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = AppTheme.palette
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.cardGap)) {
        sizes.forEach { size ->
            val isSelected = size == selected
            ChoiceTile(
                isLit = isSelected,
                onTap = { onChoose(size) },
                height = Sizes.sizeTileHeight,
                modifier = Modifier.weight(1f),
                isSelected = isSelected,
            ) { content ->
                Column(
                    Modifier.padding(horizontal = Spacing.s1, vertical = Spacing.s3),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.s2),
                ) {
                    val silhouette = if (isSelected) palette.accentOnLit else palette.onSurfaceMuted
                    Box(
                        Modifier
                            .size(silhouetteSize(size))
                            .background(silhouette, RoundedCornerShape(Radii.silhouette)),
                    )
                    AppText(
                        text = stringResource(sizeName(size)),
                        style = TextStyles.small.copy(textAlign = TextAlign.Center),
                        colour = content.text,
                        maxLines = 2,
                    )
                }
            }
        }
    }
}

private fun silhouetteSize(size: CardSize) =
    when (size) {
        CardSize.Small -> Sizes.silhouetteSmall
        CardSize.Wide -> Sizes.silhouetteWide
        CardSize.Large -> Sizes.silhouetteLarge
    }

/** "Small", "Wide", "Large". */
internal fun sizeName(size: CardSize): Int =
    when (size) {
        CardSize.Small -> R.string.edit_size_small
        CardSize.Wide -> R.string.edit_size_wide
        CardSize.Large -> R.string.edit_size_large
    }

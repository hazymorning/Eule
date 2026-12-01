package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Haptics
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles

/**
 * One scope of the reset sheet (components 8.15): its name over a summary of its changes, and Reset
 * at the end, disabled when there is nothing to reset. Reset plays `Haptics.undo`.
 */
@Composable
internal fun ResetRow(
    name: String,
    summary: String,
    isEnabled: Boolean,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = AppTheme.palette
    TextAndButton(
        gap = Spacing.s3,
        modifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.rowHeight)
            .background(palette.surfaceField, RoundedCornerShape(Radii.card))
            .padding(Spacing.s4),
        first = {
            Column {
                AppText(text = name, style = TextStyles.strong, colour = palette.onSurface, maxLines = 2)
                AppText(text = summary, style = TextStyles.support, colour = palette.onSurfaceMuted, maxLines = 2)
            }
        },
        second = {
            CompositionLocalProvider(LocalControlLevel provides ControlLevel.Backdrop) {
                QuietButton(
                    text = stringResource(R.string.edit_reset_button),
                    onTap = onReset,
                    isEnabled = isEnabled,
                    haptic = Haptics.undo,
                )
            }
        },
    )
}

/**
 * A row's text column ([first]) and its end button ([second]) side by side while they fit (as
 * [RowOrStack]). From `TextStyles.scaleOneColumn` the button always stands under the text,
 * end-aligned, `Spacing.s2` below it (components 0.7).
 */
@Composable
internal fun TextAndButton(
    gap: Dp,
    first: @Composable () -> Unit,
    second: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (TextStyles.fontScale >= TextStyles.scaleOneColumn) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
            first()
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) { second() }
        }
    } else {
        RowOrStack(gap = gap, stackGap = Spacing.s2, first = first, second = second, modifier = modifier)
    }
}

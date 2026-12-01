package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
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
    RowOrStack(
        gap = Spacing.s3,
        stackGap = Spacing.s2,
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

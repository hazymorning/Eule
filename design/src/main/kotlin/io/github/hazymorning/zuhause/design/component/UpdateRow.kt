package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles

/**
 * The update row in Settings (components 5.6; texts per phase in screens 9.2): the phase's [text]
 * and, while downloading, a progress line with [progressText]. A failed phase shows a warning mark
 * before its text. The phase's [action], when it has one, is the main button of Settings under the
 * row, with [note] under it ("Zuhause closes to install it"); without an action the note stays in
 * the row.
 */
@Composable
public fun UpdateRow(
    text: String,
    modifier: Modifier = Modifier,
    note: String? = null,
    progress: Float? = null,
    progressText: String? = null,
    isFailed: Boolean = false,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    val palette = AppTheme.palette
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = Sizes.updateRowHeight)
                .background(palette.surface, RoundedCornerShape(Radii.card))
                .padding(Spacing.s4)
                .semantics(mergeDescendants = true) {},
            horizontalArrangement = Arrangement.spacedBy(Spacing.s4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                icon = R.drawable.icon_update,
                size = scaledIconSize(IconSizes.card),
                colour = palette.onSurface,
                description = null,
            )
            PhaseText(
                text = text,
                isFailed = isFailed,
                note = note.takeIf { action == null },
                progress = progress,
                progressText = progressText,
                modifier = Modifier.weight(1f),
            )
        }
        if (action != null) {
            MainButton(
                text = action,
                onTap = onAction,
                isLarge = true,
                modifier = Modifier.fillMaxWidth().padding(top = Spacing.s3),
            )
            if (note != null) {
                AppText(
                    text = note,
                    style = TextStyles.support,
                    colour = palette.onSurfaceMuted,
                    maxLines = 2,
                    modifier = Modifier.padding(top = Spacing.s2),
                )
            }
        }
    }
}

// The phase's text, after a warning mark when it failed, and under it the note or the download's progress.
@Composable
private fun PhaseText(
    text: String,
    isFailed: Boolean,
    note: String?,
    progress: Float?,
    progressText: String?,
    modifier: Modifier,
) {
    val palette = AppTheme.palette
    Column(modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.inlineGap)) {
            if (isFailed) WarningMark(size = stateLineIconSize(IconSizes.inline), colour = palette.warning)
            AppText(text = text, style = TextStyles.strong, colour = palette.onSurface)
        }
        if (note != null) {
            AppText(
                text = note,
                style = TextStyles.support,
                colour = palette.onSurfaceMuted,
                maxLines = 2,
            )
        }
        if (progress != null && progressText != null) {
            ProgressLine(fraction = progress, text = progressText, modifier = Modifier.padding(top = Spacing.s2))
        }
    }
}

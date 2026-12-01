package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles

/**
 * The head of a sheet (components 7.3): [icon], then [name] in `headingS` over an optional [subLine]
 * (usually the room), `Spacing.s4` above the content. It titles the sheet's pane for TalkBack, which
 * starts there.
 */
@Composable
internal fun SheetHead(@DrawableRes icon: Int?, name: String, subLine: String?, modifier: Modifier = Modifier) {
    val palette = AppTheme.palette
    Row(
        modifier
            .fillMaxWidth()
            .padding(bottom = Spacing.s4)
            .semantics(mergeDescendants = true) {
                heading()
                paneTitle = name
            },
        horizontalArrangement = Arrangement.spacedBy(Spacing.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon = icon, size = scaledIconSize(IconSizes.wide), colour = palette.onSurface, description = null)
        }
        Column(Modifier.weight(1f)) {
            AppText(text = name, style = TextStyles.headingS, colour = palette.onSurface, maxLines = 2)
            if (subLine != null) {
                AppText(text = subLine, style = TextStyles.support, colour = palette.onSurfaceMuted, maxLines = 1)
            }
        }
    }
}

/**
 * A section heading inside a sheet (components 7.3), `Spacing.sheetSectionTop` above it. [aside]
 * says at its end, in `support` muted, what the automatic value is ("Automatic: Floor Lamp").
 */
@Composable
internal fun SheetSection(text: String, modifier: Modifier = Modifier, aside: String? = null) {
    if (aside == null) {
        SectionHeading(text = text, modifier = modifier.padding(top = Spacing.sheetSectionTop))
        return
    }
    val muted = AppTheme.palette.onSurfaceMuted
    Row(
        modifier
            .fillMaxWidth()
            .padding(top = Spacing.sheetSectionTop, bottom = Spacing.headingToContent)
            .heightIn(min = Sizes.sectionHeadingHeight - Spacing.headingToContent)
            .semantics(mergeDescendants = true) { heading() },
        horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
        verticalAlignment = Alignment.Bottom,
    ) {
        AppText(text = text, style = TextStyles.section, colour = muted, maxLines = 1)
        AppText(
            text = aside,
            style = TextStyles.support.copy(textAlign = TextAlign.End),
            colour = muted,
            modifier = Modifier.weight(1f),
            maxLines = 1,
        )
    }
}

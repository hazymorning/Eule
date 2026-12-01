package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
 * (usually the room, a name cut to one line; fixed copy unless [isSubLineName], which wraps),
 * `Spacing.s4` above the content. With [format], the name is set into its `NAME_SLOT` and only the
 * name is cut ("Sign out of …?"). It titles the sheet's pane for TalkBack, which
 * starts there.
 */
@Composable
internal fun SheetHead(
    @DrawableRes icon: Int?,
    name: String,
    subLine: String?,
    modifier: Modifier = Modifier,
    isSubLineName: Boolean = true,
    format: String? = null,
) {
    val palette = AppTheme.palette
    val title = format?.replace(oldValue = NAME_SLOT, newValue = name) ?: name
    Row(
        modifier
            .fillMaxWidth()
            .padding(bottom = Spacing.s4)
            .semantics(mergeDescendants = true) {
                heading()
                paneTitle = title
            },
        horizontalArrangement = Arrangement.spacedBy(Spacing.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon = icon, size = scaledIconSize(IconSizes.wide), colour = palette.onSurface, description = null)
        }
        HeadText(
            name = name,
            format = format,
            subLine = subLine,
            isSubLineName = isSubLineName,
            modifier = Modifier.weight(1f),
        )
    }
}

// The name (set into [format] where there is one, only the name cut) over the sub-line.
@Composable
private fun HeadText(
    name: String,
    format: String?,
    subLine: String?,
    isSubLineName: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = AppTheme.palette
    BoxWithConstraints(modifier) {
        val maxWidth = constraints.maxWidth
        Column {
            val shown =
                format?.let { words ->
                    rememberNameInFormat(
                        name = name,
                        format = words,
                        style = TextStyles.headingS,
                        maxWidth = maxWidth,
                        maxLines = 2,
                    )
                } ?: name
            AppText(text = shown, style = TextStyles.headingS, colour = palette.onSurface, maxLines = 2)
            if (subLine != null) {
                AppText(
                    text = subLine,
                    style = TextStyles.support,
                    colour = palette.onSurfaceMuted,
                    maxLines = if (isSubLineName) 1 else Int.MAX_VALUE,
                )
            }
        }
    }
}

/**
 * A section heading inside a sheet (components 7.3), `Spacing.sheetSectionTop` above it. [aside]
 * says at its end, in `support` muted, what the automatic value is ("Automatic: Floor Lamp").
 */
@Composable
internal fun SheetSection(
    text: String,
    modifier: Modifier = Modifier,
    aside: String? = null,
    isName: Boolean = false,
) {
    if (aside == null) {
        SectionHeading(text = text, modifier = modifier.padding(top = Spacing.sheetSectionTop), isName = isName)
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

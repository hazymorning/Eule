package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles
import io.github.hazymorning.zuhause.design.TouchTargets

/**
 * A heading over a section (components 5.4): "Favourites", "Rooms", a level, a section of a sheet.
 * `section`, muted, at the bottom of a 40 dp row with `Spacing.headingToContent` under it. Fixed
 * copy wraps and is never cut; a heading that [isName] (a level, a room) takes at most two lines.
 * A [link] ("All rooms ›", or "New room" after [linkIcon]) sits at the end and makes the row 48 dp
 * high. While [isPending] a ring stands before the text ("Looking for Home Assistant").
 */
@Composable
public fun SectionHeading(
    text: String,
    modifier: Modifier = Modifier,
    isPending: Boolean = false,
    link: String? = null,
    onLink: () -> Unit = {},
    @DrawableRes linkIcon: Int? = null,
    isName: Boolean = false,
) {
    val muted = AppTheme.palette.onSurfaceMuted
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = if (link == null) Sizes.sectionHeadingHeight else TouchTargets.min)
            .padding(bottom = Spacing.headingToContent),
        horizontalArrangement = Arrangement.spacedBy(Spacing.inlineGap),
        verticalAlignment = if (link == null) Alignment.Bottom else Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) { heading() },
            horizontalArrangement = Arrangement.spacedBy(Spacing.inlineGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isPending) PendingRing(colour = { muted })
            AppText(
                text = text,
                style = TextStyles.section,
                colour = muted,
                maxLines = if (isName) 2 else Int.MAX_VALUE,
            )
        }
        if (link != null) TextLink(text = link, onTap = onLink, leadingIcon = linkIcon)
    }
}

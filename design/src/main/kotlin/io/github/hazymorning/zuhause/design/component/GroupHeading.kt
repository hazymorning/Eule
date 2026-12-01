package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles
import io.github.hazymorning.zuhause.design.TouchTargets
import io.github.hazymorning.zuhause.design.sectionSpec

/**
 * The heading of a group in a room (components 4.7): its [name] in `section`, muted, up to two lines,
 * `Spacing.sectionGap` above it and `Spacing.headingToContent` to the cards. In edit mode the name is
 * followed by the rename mark and a tap on it calls [onRename]; the grip sits at the end, and [grip]
 * is the input that moves the group by it.
 */
@Composable
public fun GroupHeading(
    name: String,
    modifier: Modifier = Modifier,
    isEditing: Boolean = false,
    onRename: () -> Unit = {},
    grip: Modifier = Modifier,
) {
    val palette = AppTheme.palette
    Row(
        modifier
            .fillMaxWidth()
            .padding(top = Spacing.sectionGap)
            .heightIn(min = Sizes.groupHeadingHeight),
        verticalAlignment = Alignment.Bottom,
    ) {
        val text = Modifier.weight(1f).padding(bottom = Spacing.headingToContent).semantics { heading() }
        Row(
            if (isEditing) text.tappable(onTap = onRename, onTapLabel = null, onEdit = null) else text,
            horizontalArrangement = Arrangement.spacedBy(Spacing.inlineGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppText(
                text = name,
                style = TextStyles.section,
                colour = palette.onSurfaceMuted,
                maxLines = 2,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (isEditing) {
                Icon(
                    icon = R.drawable.icon_rename,
                    size = lineIconSize(IconSizes.inline, sectionSpec),
                    colour = palette.onSurfaceMuted,
                    description = null,
                )
            }
        }
        if (isEditing) {
            Box(grip.size(TouchTargets.min).touchTargetOutline(), contentAlignment = Alignment.Center) {
                Icon(
                    icon = R.drawable.icon_move,
                    size = scaledIconSize(IconSizes.card),
                    colour = palette.onSurface,
                    description = null,
                )
            }
        }
    }
}

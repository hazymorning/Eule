package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles

/**
 * The line under a field, button or slab that says why something failed (components 2.6), in
 * `warning` after a warning mark, `Spacing.s2` below what it belongs to. TalkBack reads it when it
 * appears.
 */
@Composable
public fun ErrorLine(text: String, modifier: Modifier = Modifier) {
    val warning = AppTheme.palette.warning
    Row(
        modifier
            .padding(top = Spacing.s2)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(Spacing.inlineGap),
        verticalAlignment = Alignment.Top,
    ) {
        WarningMark(size = stateLineIconSize(IconSizes.inline), colour = warning)
        AppText(text = text, style = TextStyles.support, colour = warning, maxLines = 3)
    }
}

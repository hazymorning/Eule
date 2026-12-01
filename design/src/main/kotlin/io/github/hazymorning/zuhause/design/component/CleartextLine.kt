package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles
import io.github.hazymorning.zuhause.design.supportSpec

/**
 * The line that says a connection is plain http (components 8.22): the cleartext icon and [text] in
 * `support`, muted, up to three lines, `Spacing.s2` below what it belongs to (Connect's address
 * field, Settings' Home Assistant rows). It informs and never warns, so it is no live region.
 */
@Composable
public fun CleartextLine(text: String, modifier: Modifier = Modifier) {
    val muted = AppTheme.palette.onSurfaceMuted
    Row(
        modifier
            .padding(top = Spacing.s2)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(Spacing.inlineGap),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            icon = R.drawable.icon_cleartext,
            size = lineIconSize(IconSizes.inline, supportSpec),
            colour = muted,
            description = null,
        )
        AppText(text = text, style = TextStyles.support, colour = muted, maxLines = 3)
    }
}

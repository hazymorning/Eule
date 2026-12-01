package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles

/**
 * One proposed room on the room proposal (components 8.20): its [name] in `strong` over the
 * [devices] line in `support`, muted ("6 devices: Deckenlampe, Stehlampe and 4 more"), each up to
 * two lines, on `surface`. It is not pressable; the screen stacks the rows `Spacing.cardGap` apart.
 * TalkBack reads it as one node, "name, devices line".
 */
@Composable
public fun ProposedRoomRow(name: String, devices: String, modifier: Modifier = Modifier) {
    val palette = AppTheme.palette
    Column(
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.rowHeight)
            .background(palette.surface, RoundedCornerShape(Radii.card))
            .padding(Spacing.s4)
            .clearAndSetSemantics { contentDescription = "$name, $devices" },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start,
    ) {
        AppText(text = name, style = TextStyles.strong, colour = palette.onSurface, maxLines = 2)
        AppText(text = devices, style = TextStyles.support, colour = palette.onSurfaceMuted, maxLines = 2)
    }
}

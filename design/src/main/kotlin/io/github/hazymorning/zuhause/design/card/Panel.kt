package io.github.hazymorning.zuhause.design.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.raised

/** A raised card around controls that are not a device card: the remote's status and its playback. */
@Composable
public fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier =
        modifier
            .fillMaxWidth()
            .raised(RoundedCornerShape(Radii.card))
            .padding(horizontal = Spacing.cardCompact, vertical = Spacing.grid),
        verticalArrangement = Arrangement.spacedBy(Spacing.grid),
        content = content,
    )
}

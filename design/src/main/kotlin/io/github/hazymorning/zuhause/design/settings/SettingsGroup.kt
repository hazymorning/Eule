package io.github.hazymorning.zuhause.design.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import io.github.hazymorning.zuhause.design.theme.Enclosed
import io.github.hazymorning.zuhause.design.theme.OnSurface
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.concentric
import io.github.hazymorning.zuhause.design.theme.raised

/** A raised card of [rows] with hairlines between them: a Settings group, the speaker group. */
@Composable
public fun SettingsGroup(rows: List<@Composable () -> Unit>, modifier: Modifier = Modifier) {
    val divider = Zuhause.colours.hairline
    val radius = concentric(Radii.card)
    Enclosed(radius = radius, inset = Spacing.inset) {
        Column(
            modifier = modifier.fillMaxWidth().raised(RoundedCornerShape(radius)).padding(horizontal = Spacing.inset),
        ) {
            rows.forEachIndexed { index, row ->
                Column(
                    modifier =
                    if (index == 0) {
                        Modifier
                    } else {
                        Modifier.drawBehind { drawRect(divider, size = size.copy(height = Sizes.hairline.toPx())) }
                    },
                ) { OnSurface { row() } }
            }
        }
    }
}

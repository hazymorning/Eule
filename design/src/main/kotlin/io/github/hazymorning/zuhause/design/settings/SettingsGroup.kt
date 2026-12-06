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
import io.github.hazymorning.zuhause.design.theme.block
import io.github.hazymorning.zuhause.design.theme.concentric

/**
 * [rows] with hairlines between them, on one face: a Settings group, the speaker group, a device's readings. They lie
 * on a block ([block]): on the page as quiet as a tile that is off, their controls in the tone they have on such a tile
 * ([Zuhause.controlFace]); on a face that floats or is on ([OnSurface]), such as a sheet, a shade off that face, as its
 * other blocks of content do. Either way the face holds the rows: each keeps the same air above and under its words,
 * the first and the last too, and the group ends where its face does, so that a table at a sheet's foot stands as
 * evenly in its margins as a button.
 */
@Composable
public fun SettingsGroup(rows: List<@Composable () -> Unit>, modifier: Modifier = Modifier) {
    val divider = Zuhause.colours.hairline
    val isFlat = Zuhause.isOnSurface
    val radius = concentric(if (isFlat) Radii.key else Radii.card)
    val shape = RoundedCornerShape(radius)
    Enclosed(radius = radius, inset = Spacing.inset) {
        Column(
            modifier =
            modifier
                .fillMaxWidth()
                .block(shape)
                .padding(horizontal = Spacing.inset),
        ) {
            rows.forEachIndexed { index, row ->
                Column(
                    modifier =
                    if (index == 0) {
                        Modifier
                    } else {
                        Modifier.drawBehind { drawRect(divider, size = size.copy(height = Sizes.hairline.toPx())) }
                    },
                ) {
                    row()
                }
            }
        }
    }
}

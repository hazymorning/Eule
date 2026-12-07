package io.github.hazymorning.zuhause.design.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import io.github.hazymorning.zuhause.design.theme.OnSurface
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.block

/**
 * [rows] with hairlines between them, on one face: a Settings group, the speaker group, a device's readings. They lie
 * on a block ([block]): on the page as quiet as a tile that is off, their controls in the tone they have on such a tile
 * ([Zuhause.controlFace]); on a face that floats or is on ([OnSurface]), such as a sheet, a shade off that face, as its
 * other blocks of content do. Either way the face holds the rows: each keeps the same air above and under its words,
 * the first and the last too, and the group ends where its face does, so that a table at a sheet's foot stands as
 * evenly in its margins as a button. A row that is a card of its own on the page, such as a switch ([SwitchBar]), lies
 * right on the group's face. [keys], where given, name the rows, so that each keeps what it holds as rows come and go
 * before it.
 */
@Composable
public fun SettingsGroup(rows: List<@Composable () -> Unit>, modifier: Modifier = Modifier, keys: List<Any>? = null) {
    val divider = Zuhause.colours.hairline
    val shape = RoundedCornerShape(Radii.card)
    Column(
        modifier =
        modifier
            .fillMaxWidth()
            .block(shape)
            .padding(horizontal = Spacing.inset),
    ) {
        rows.forEachIndexed { index, row ->
            key(keys?.getOrNull(index) ?: index) {
                Column(
                    modifier =
                    if (index == 0) {
                        Modifier
                    } else {
                        Modifier.drawBehind { drawRect(divider, size = size.copy(height = Sizes.hairline.toPx())) }
                    },
                ) {
                    CompositionLocalProvider(LocalIsInGroup provides true, content = row)
                }
            }
        }
    }
}

/** Whether what lays out here is a row of a group ([SettingsGroup]), which lies on the group's face already. */
internal val LocalIsInGroup = staticCompositionLocalOf { false }

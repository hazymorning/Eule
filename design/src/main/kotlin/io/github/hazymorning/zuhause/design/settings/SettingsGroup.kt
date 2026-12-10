package io.github.hazymorning.zuhause.design.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.theme.Enclosed
import io.github.hazymorning.zuhause.design.theme.OnSurface
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.block
import io.github.hazymorning.zuhause.design.theme.rounded

/**
 * [rows] one under another on one face, each as tall as every control ([Sizes.control]) and nothing between them: no
 * line, which would only draw a fine edge where the rows' height already parts them. A Settings group, the speaker
 * group, a device's readings. They lie on a block ([block]): on the page as quiet as a tile that is off, their controls
 * in the tone they have on such a tile ([Zuhause.controlFace]); on a face that floats or is on ([OnSurface]), such as a
 * sheet, on a control's face, as every control and row of a sheet lies on the one face. Either way the face holds the
 * rows: each keeps the same air above and under its words, the first and the last too, and the group ends where its
 * face does, so that a group at a sheet's foot stands as evenly in its margins as a key. The group is a surface
 * ([Radii.card]), a card's corner on the page and nested in a sheet's in a sheet, and every corner in its rows is
 * nested in its own ([Enclosed]).
 */
@Composable
public fun SettingsGroup(rows: List<@Composable () -> Unit>, modifier: Modifier = Modifier) {
    val corner = Radii.card
    val inset = Zuhause.inset
    Column(
        modifier =
        modifier
            .fillMaxWidth()
            .block(rounded(corner))
            .padding(horizontal = inset),
    ) {
        Enclosed(corner = corner, inset = inset) {
            rows.forEach { row -> CompositionLocalProvider(LocalIsInGroup provides true, content = row) }
        }
    }
}

/** Whether what lays out here is a row of a group ([SettingsGroup]), which lies on the group's face already. */
internal val LocalIsInGroup = staticCompositionLocalOf { false }

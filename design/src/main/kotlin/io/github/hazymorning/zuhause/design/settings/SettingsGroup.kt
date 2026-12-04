package io.github.hazymorning.zuhause.design.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import io.github.hazymorning.zuhause.design.theme.Enclosed
import io.github.hazymorning.zuhause.design.theme.OnSurface
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.concentric
import io.github.hazymorning.zuhause.design.theme.endingOnWords
import io.github.hazymorning.zuhause.design.theme.raised

/**
 * [rows] with hairlines between them: a Settings group, the speaker group. On the page they lie on a raised card. On
 * a face that floats or is on ([OnSurface]), such as a sheet, they lie right on that face instead, as wide as what it
 * holds, as nothing there is lifted further; their last row then keeps no air under its words ([LocalIsLastRow]), so
 * that the group ends where its words do, as a sheet's other blocks of words end.
 */
@Composable
public fun SettingsGroup(rows: List<@Composable () -> Unit>, modifier: Modifier = Modifier) {
    val divider = Zuhause.colours.hairline
    val isFlat = Zuhause.isOnSurface
    val radius = concentric(Radii.card)
    val group = @Composable {
        rows.forEachIndexed { index, row ->
            val isLast = isFlat && index == rows.lastIndex
            Column(
                modifier =
                Modifier
                    .then(if (isLast) Modifier.endingOnWords() else Modifier)
                    .then(
                        if (index == 0) {
                            Modifier
                        } else {
                            Modifier.drawBehind { drawRect(divider, size = size.copy(height = Sizes.hairline.toPx())) }
                        },
                    ),
            ) {
                CompositionLocalProvider(LocalIsLastRow provides isLast) { OnSurface { row() } }
            }
        }
    }
    if (isFlat) {
        Column(modifier = modifier.fillMaxWidth()) { group() }
    } else {
        Enclosed(radius = radius, inset = Spacing.inset) {
            Column(
                modifier = modifier.fillMaxWidth().raised(RoundedCornerShape(radius)).padding(horizontal = Spacing.inset),
            ) { group() }
        }
    }
}

/**
 * Whether a row is the last of a group that lies right on a sheet ([SettingsGroup]): it then keeps no air of its own
 * under its words, and no least height, so that the sheet's margin under it is measured from its letters.
 */
internal val LocalIsLastRow: ProvidableCompositionLocal<Boolean> = compositionLocalOf { false }

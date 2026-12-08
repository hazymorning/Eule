package io.github.hazymorning.zuhause.design.control

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * What a sheet's control is set to, such as a thermostat's target, with the [keys] that step it at the row's end,
 * beside the value they change, such as minus and plus: the [value], as large as the sheet's title, over the word for
 * what it is ([label], "Target"), so that it does not read as the state the sheet's head tells, such as the temperature
 * the room has. It starts on the sheet's line, as all words on a sheet do, and TalkBack reads it out as it changes.
 */
@Composable
public fun SetValue(label: String, value: String, modifier: Modifier = Modifier, keys: @Composable () -> Unit = {}) {
    val colours = Zuhause.colours
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.item),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier =
            Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) {
                    liveRegion = LiveRegionMode.Polite
                    contentDescription = listOf(label, value).joinToString(separator = ", ")
                },
        ) {
            Text(text = value, style = Zuhause.type.headline, colour = colours.textPrimary, maxLines = 1)
            Text(text = label, style = Zuhause.type.label, colour = colours.textSecondary)
        }
        keys()
    }
}

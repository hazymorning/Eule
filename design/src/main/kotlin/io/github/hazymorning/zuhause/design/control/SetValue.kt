package io.github.hazymorning.zuhause.design.control

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * What a sheet's control is set to, as the minus and plus at the sheet's foot step it: the [value], as large as the
 * sheet's title, over the word for what it is ([label], "Target"), so that it does not read as the state the sheet's
 * head tells, such as a thermostat's target under the temperature its room has. It starts on the sheet's line, as all
 * words on a sheet do, and TalkBack reads it out as it changes.
 */
@Composable
public fun SetValue(label: String, value: String, modifier: Modifier = Modifier) {
    val colours = Zuhause.colours
    Column(
        modifier =
        modifier.semantics(mergeDescendants = true) {
            liveRegion = LiveRegionMode.Polite
            contentDescription = listOf(label, value).joinToString(separator = ", ")
        },
    ) {
        Text(text = value, style = Zuhause.type.headline, colour = colours.textPrimary, maxLines = 1)
        Text(text = label, style = Zuhause.type.label, colour = colours.textSecondary)
    }
}

package io.github.hazymorning.zuhause.design.control

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * What a sheet or a card holds, under its name: the one way a control or a group is named, so that no two names on a
 * sheet look or stand apart differently. On one line, its [label] at the start, quiet, and its [value] in the ink at
 * the end where the control does not show it itself, such as a slider's or a target's that keys step; a related gap
 * under them, the [content] across the width: a slider, a field, tabs, keys, a graph or a group of rows. A sheet's
 * blocks stand a group's gap apart around it.
 *
 * A value that keys step is read out as it changes ([isLive]). The label heads what it names for TalkBack.
 */
@Composable
public fun Labelled(
    label: String,
    modifier: Modifier = Modifier,
    value: String? = null,
    isLive: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.related)) {
        LabelLine(label = label, value = value, isLive = isLive)
        content()
    }
}

/**
 * What a control sets and its value, on one line in the words of a sheet's rows: [label] quiet at the start, taking
 * what [value] leaves, and the value in the ink at its end, where there is one.
 */
@Composable
internal fun LabelLine(label: String, value: String?, modifier: Modifier = Modifier, isLive: Boolean = false) {
    val colours = Zuhause.colours
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                heading()
                if (isLive) liveRegion = LiveRegionMode.Polite
            },
        horizontalArrangement = Arrangement.spacedBy(Spacing.item),
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(text = label, style = Zuhause.type.body, colour = colours.textSecondary, modifier = Modifier.weight(1f))
        if (value != null) Text(text = value, style = Zuhause.type.body, colour = colours.textPrimary)
    }
}

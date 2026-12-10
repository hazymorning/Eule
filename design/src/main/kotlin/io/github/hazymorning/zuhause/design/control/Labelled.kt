package io.github.hazymorning.zuhause.design.control

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * What a sheet or a page holds under a name, where nothing in it says what it is: the one way a group or a control is
 * named, so that no two names look or stand apart differently. Its [label] quiet in the words of a row, on a sheet on
 * its content line with the words of the rows under it ([Zuhause.indent]), a related gap under it the [content]
 * across the width: a group of rows, a field, or a setting's slider or tabs. A control that
 * tells what it sets itself, by its value, its glyphs or its choices, stands without one, as do a sheet's keys, its
 * device's slider and its graph. A sheet's blocks stand a group's gap apart around it. The label heads what it names
 * for TalkBack.
 */
@Composable
public fun Labelled(label: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.related)) {
        Text(
            text = label,
            style = Zuhause.type.body,
            colour = Zuhause.colours.textSecondary,
            modifier = Modifier.fillMaxWidth().padding(horizontal = Zuhause.indent).semantics { heading() },
        )
        content()
    }
}

package io.github.hazymorning.zuhause.design.weather

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/** A small measured value under its label, three to a row: Feels like, Wind, Humidity. */
@Composable
public fun StatBox(label: String, value: String, modifier: Modifier = Modifier) {
    val colours = Zuhause.colours
    val shape = RoundedCornerShape(Radii.chip)
    Column(
        modifier =
        modifier
            .semantics(mergeDescendants = true) {}
            .background(colours.surfaceMuted, shape)
            .border(Sizes.hairline, colours.rim, shape)
            .padding(Spacing.statBox),
    ) {
        Text(text = label, style = Zuhause.type.small, colour = colours.inkMuted, maxLines = 2)
        Text(
            text = value,
            style = Zuhause.type.stat,
            colour = colours.ink,
            modifier = Modifier.padding(top = Spacing.statValue),
        )
    }
}

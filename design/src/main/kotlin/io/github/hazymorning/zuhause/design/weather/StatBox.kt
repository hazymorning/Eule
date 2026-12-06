package io.github.hazymorning.zuhause.design.weather

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.block
import io.github.hazymorning.zuhause.design.theme.concentric

/**
 * A small measured value under its label, three to a row: Feels like, Wind, Humidity. It is a block as every other
 * one, its words a surface's inset in from its edges.
 */
@Composable
public fun StatBox(label: String, value: String, modifier: Modifier = Modifier) {
    val colours = Zuhause.colours
    val shape = RoundedCornerShape(concentric(Radii.key))
    Column(
        modifier =
        modifier
            .semantics(mergeDescendants = true) {}
            .block(shape)
            .padding(Spacing.inset),
        verticalArrangement = Arrangement.spacedBy(Spacing.line),
    ) {
        Text(text = label, style = Zuhause.type.label, colour = colours.textSecondary, maxLines = 2)
        Text(text = value, style = Zuhause.type.heading, colour = colours.textPrimary)
    }
}

package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import io.github.hazymorning.zuhause.design.palette.contrast
import io.github.hazymorning.zuhause.design.palette.over

/**
 * A role on a background, named by [names] and coloured by [colours] (role first), with the
 * contrast foundations 9.1 to 9.4 require of it and how the catalog shows it.
 */
internal class RolePair(names: Pair<String, String>, colours: Pair<Color, Color>, val minimum: Double, val kind: Kind) {
    /** Text on its background, an icon or outline on it, or two surfaces side by side. */
    enum class Kind { Text, NonText, Separation }

    val label: String = "${names.first} on ${names.second}"
    val foreground: Color = colours.first
    val background: Color = colours.second

    // A translucent role is drawn over its background first.
    val ratio: Double =
        contrast(first = over(layer = foreground, background = background.toArgb()), second = background.toArgb())
}

package io.github.hazymorning.zuhause.design.palette

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import java.util.Locale

/** One requirement of foundations 9.1 to 9.4 and whether it holds; its text says why it fails. */
data class Requirement(private val description: String, val holds: Boolean) {
    override fun toString(): String = description
}

/**
 * The first of [colours] on the second at [minimum] or more; a translucent foreground is drawn
 * over its background first.
 */
fun pair(name: String, colours: Pair<Color, Color>, minimum: Double): Requirement {
    val (foreground, background) = colours
    val drawn = over(layer = foreground, background = background.toArgb())
    val ratio = contrast(first = drawn, second = background.toArgb())
    val description = "$name ${foreground.hex} on ${background.hex}: ${ratio.formatted} < $minimum"
    return Requirement(description = description, holds = ratio >= minimum)
}

fun ratio(name: String, ratio: Double, minimum: Float): Requirement =
    Requirement(description = "$name: ${ratio.formatted} < $minimum", holds = ratio >= minimum)

private val Color.hex: String get() = String.format(Locale.ROOT, "#%08X", toArgb())

private val Double.formatted: String get() = String.format(Locale.ROOT, "%.2f", this)

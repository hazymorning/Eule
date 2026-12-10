package io.github.hazymorning.zuhause.render

import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.haclient.Home

/**
 * A screen or component the render harness shows: each named state turns the live home into it. A
 * specimen that does not [needHome] gets none and renders once, not once per instance. A specimen
 * that is [tall] is rendered as tall as its content, at the phone's width. The states in [sheets]
 * show a sheet on the dimmed canvas, whose margins the harness measures, and the height of its
 * controls and the gap between them, but for those in [pictures], whose picture, such as a
 * camera's still, keeps its own shape. The states in [scrolls]
 * show the screen's list scrolled down by so many dp, those in [taps] the screen after a tap on each
 * node with those test tags in turn, before any scroll, and those in [pulls] the screen while a
 * finger pulls its list down by so many dp and holds it there.
 */
data class Specimen(
    val name: String,
    val states: Map<String, @Composable (Home?) -> Unit>,
    val needHome: Boolean = true,
    val tall: Boolean = false,
    val sheets: Set<String> = emptySet(),
    val pictures: Set<String> = emptySet(),
    val scrolls: Map<String, Float> = emptyMap(),
    val taps: Map<String, List<String>> = emptyMap(),
    val pulls: Map<String, Float> = emptyMap(),
)

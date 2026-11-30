package io.github.hazymorning.zuhause.render

import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.haclient.Home

/** A screen or component the render harness shows: each named state turns the live home into it. */
data class Specimen(val name: String, val states: Map<String, @Composable (Home) -> Unit>)

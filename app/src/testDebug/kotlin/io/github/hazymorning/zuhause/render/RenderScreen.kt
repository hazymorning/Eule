package io.github.hazymorning.zuhause.render

import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.haclient.Home

/** A screen as the render harness shows it: each named state turns the live home into the screen. */
data class RenderScreen(val name: String, val states: Map<String, @Composable (Home) -> Unit>)

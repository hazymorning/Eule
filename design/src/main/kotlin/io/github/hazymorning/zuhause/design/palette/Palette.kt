package io.github.hazymorning.zuhause.design.palette

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
public data class Palette(public val surface: Color)

internal val lightPalette = Palette(surface = Color(0xFFF4F1EC))

internal val darkPalette = Palette(surface = Color(0xFF1C1B19))

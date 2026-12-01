package io.github.hazymorning.zuhause.design.component

import androidx.compose.ui.graphics.Color

/** The roles a button draws with; null [fill] draws no fill. */
internal data class ButtonRoles(val fill: Color?, val pressedFill: Color?, val content: Color)

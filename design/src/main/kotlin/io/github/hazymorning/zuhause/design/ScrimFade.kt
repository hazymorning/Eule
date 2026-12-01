package io.github.hazymorning.zuhause.design

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

/** A colour that fades from [colour] at the top edge to transparent [length] below it. */
@Immutable
public data class ScrimFade(public val colour: Color, public val length: Dp)

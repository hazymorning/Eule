package io.github.hazymorning.zuhause.design

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp

/** A dashed stroke drawn inside its shape, starting at the top-left corner after the radius, clockwise. */
@Immutable
public data class DashedStroke(public val width: Dp, public val dash: Dp, public val gap: Dp)

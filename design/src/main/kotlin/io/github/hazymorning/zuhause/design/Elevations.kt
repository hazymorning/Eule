package io.github.hazymorning.zuhause.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The one elevation: a card or room card lifted while it is dragged in edit mode. */
public object Elevations {
    public val dragLift: Dp = 12.dp
    public val dragLiftAmbient: Color = Color.Black.copy(alpha = 0.12f)
    public val dragLiftSpot: Color = Color.Black.copy(alpha = 0.22f)
    public val dragLiftScale: Float = 1.04f
}

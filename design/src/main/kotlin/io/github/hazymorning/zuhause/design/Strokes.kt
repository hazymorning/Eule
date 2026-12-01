package io.github.hazymorning.zuhause.design

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

public object Strokes {
    /** The rendered stroke of every icon at every size (foundations 6.3). */
    public val icon: Dp = 1.75.dp
    public val error: Dp = 2.dp
    public val unavailable: DashedStroke = DashedStroke(width = 1.5.dp, dash = 6.dp, gap = 4.dp)
    public val hidden: DashedStroke = DashedStroke(width = 1.5.dp, dash = 6.dp, gap = 4.dp)
    public val dropSlot: DashedStroke = DashedStroke(width = 2.dp, dash = 8.dp, gap = 6.dp)
    public val selectionGap: Dp = 3.dp
    public val selection: Dp = 3.dp

    /** Drawn outside the shape, [focusOffset] away from it. */
    public val focus: Dp = 3.dp
    public val focusOffset: Dp = 2.dp
    public val hairline: Dp = 1.dp
    public val ring: Dp = 2.dp
    public val coverEdge: Dp = 2.dp
    public val coverEdgeSheet: Dp = 3.dp
    public val hold: Dp = 4.dp
    public val holdTick: Dp = 2.dp
    public val fieldFocus: Dp = 2.dp
    public val imageRing: Dp = 1.dp
    public val cropFrame: Dp = 2.dp
}

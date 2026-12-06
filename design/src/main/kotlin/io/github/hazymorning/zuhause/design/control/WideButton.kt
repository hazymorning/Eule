package io.github.hazymorning.zuhause.design.control

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.concentric
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * The one main action of a screen across its width, filled with the primary ink, as the accent marks only a control
 * that is on or chosen; [isQuiet] makes it the muted way past it, such as "Skip", on a control's face. While
 * [isPending] a ring turns beside its text and further taps do nothing.
 */
@Composable
public fun WideButton(
    text: String,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    isPending: Boolean = false,
    isQuiet: Boolean = false,
) {
    val colours = Zuhause.colours
    val fill = if (isQuiet) Zuhause.controlFace else colours.textPrimary
    val ink = if (isQuiet) colours.textPrimary else colours.bg
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.touch)
            .tappable(onTap = onTap, isEnabled = !isPending)
            .background(fill, RoundedCornerShape(concentric(Radii.key)))
            .padding(horizontal = Spacing.inset, vertical = Spacing.row),
        horizontalArrangement = Arrangement.spacedBy(Spacing.related, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = text, style = Zuhause.type.label, colour = ink, align = TextAlign.Center)
        if (isPending) Box(Modifier.size(Sizes.iconSmall).pendingRing(isPending = true, colour = ink))
    }
}

package io.github.hazymorning.zuhause.design.control

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.concentric

/**
 * A wide button that runs [onHeld] after a hold of about a second, for locking and unlocking; the
 * fill sweeps across it while the finger stays. [isWarning] colours it terracotta, as for unlocking.
 */
@Composable
public fun HoldButton(
    label: String,
    glyph: Glyph,
    onHeld: () -> Unit,
    modifier: Modifier = Modifier,
    isWarning: Boolean = false,
) {
    val colours = Zuhause.colours
    val progress = rememberHoldProgress()
    val soft = if (isWarning) colours.warningSurface else colours.accentSoft
    val strong = if (isWarning) colours.warning else colours.accent
    val ink = if (isWarning) colours.onWarning else colours.onAccent
    val shape = RoundedCornerShape(concentric(Radii.card))
    val inkNow = if (progress.value > HALF) ink else strong
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .holdToRun(progress = progress, description = label, onHeld = onHeld)
            .clip(shape)
            .background(soft)
            .drawBehind { drawRect(color = strong, size = size.copy(width = size.width * progress.value)) }
            .padding(horizontal = Spacing.l, vertical = Spacing.inset),
        horizontalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlyphIcon(glyph = glyph, tint = inkNow)
        Text(text = label, style = Zuhause.type.label, colour = inkNow)
    }
}

private const val HALF = 0.5f

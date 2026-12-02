package io.github.hazymorning.zuhause.design.control

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * Buttons side by side in one muted tray, as a blind's Open, Stop and Close, one under the other when a word would
 * break; each tap ticks.
 */
@Composable
public fun ButtonTray(
    labels: List<String>,
    onTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
) {
    val colours = Zuhause.colours
    val haptics = LocalHapticFeedback.current
    Tray(labels = labels, modifier = modifier.alpha(if (isEnabled) 1f else Alphas.disabled)) { index, segment ->
        val tap = {
            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
            onTap(index)
        }
        Box(
            modifier =
            segment
                .heightIn(min = Sizes.touch)
                .tappable(onTap = tap, isEnabled = isEnabled)
                .background(color = colours.surface, shape = RoundedCornerShape(Radii.segment))
                .padding(vertical = Spacing.segmentVertical, horizontal = Spacing.buttons),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = labels[index], style = Zuhause.type.chip, colour = colours.ink, align = TextAlign.Center)
        }
    }
}

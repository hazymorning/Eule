package io.github.hazymorning.zuhause.design.control

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.tappable

/** Mode chips in one tray, such as Heat, Auto and Off; the [selected] one is filled with the accent. */
@Composable
public fun SegmentedChoice(
    options: List<String>,
    selected: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colours = Zuhause.colours
    val haptics = LocalHapticFeedback.current
    val choose = { index: Int ->
        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        onSelect(index)
    }
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .background(color = colours.surfaceMuted, shape = RoundedCornerShape(Radii.block))
            .padding(Spacing.segment),
        horizontalArrangement = Arrangement.spacedBy(Spacing.segment),
    ) {
        options.forEachIndexed { index, option ->
            val isSelected = index == selected
            val fill by animateColorAsState(
                if (isSelected) colours.accent else colours.surfaceMuted,
                Motion.state(),
                label = "fill",
            )
            val ink by animateColorAsState(
                if (isSelected) colours.onAccent else colours.ink,
                Motion.state(),
                label = "ink",
            )
            Box(
                modifier =
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .semantics { this.selected = isSelected }
                    .tappable(onTap = { choose(index) }, role = Role.RadioButton)
                    .background(color = fill, shape = RoundedCornerShape(Radii.segment))
                    .padding(vertical = Spacing.segmentVertical, horizontal = Spacing.buttons),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = option, style = Zuhause.type.chip, colour = ink, align = TextAlign.Center)
            }
        }
    }
}

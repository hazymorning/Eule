package io.github.hazymorning.zuhause.design.control

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * Mode chips in one tray, such as Heat, Auto and Off; the [selected] one is filled with the accent. When a word of an
 * option would not fit its share of the width, as at a large font scale, the options stand one under the other.
 */
@Composable
public fun SegmentedChoice(
    options: List<String>,
    selected: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val segment = @Composable { index: Int, segmentModifier: Modifier ->
        Segment(
            option = options[index],
            isSelected = index == selected,
            onTap = {
                haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onSelect(index)
            },
            modifier = segmentModifier,
        )
    }
    Tray(labels = options, modifier = modifier, segment = segment)
}

/**
 * Segments side by side on a muted tray, one under the other when a word of a [labels] entry would not fit its share
 * of the width. [segment] draws segment index with the modifier that sizes it.
 */
@Composable
internal fun Tray(labels: List<String>, modifier: Modifier, segment: @Composable (Int, Modifier) -> Unit) {
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(
        modifier =
        modifier
            .fillMaxWidth()
            .background(color = Zuhause.colours.surfaceMuted, shape = RoundedCornerShape(Radii.block))
            .padding(Spacing.segment),
    ) {
        val share = (maxWidth - Spacing.segment * (labels.size - 1)) / labels.size - Spacing.buttons * 2
        val widest =
            labels.flatMap { it.split(' ') }.maxOfOrNull { word ->
                measurer.measure(word, Zuhause.type.chip).size.width
            } ?: 0
        if (widest > with(LocalDensity.current) { share.roundToPx() }) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.segment)) {
                labels.indices.forEach { segment(it, Modifier.fillMaxWidth()) }
            }
        } else {
            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(Spacing.segment),
            ) {
                labels.indices.forEach { segment(it, Modifier.weight(1f).fillMaxHeight()) }
            }
        }
    }
}

@Composable
private fun Segment(option: String, isSelected: Boolean, onTap: () -> Unit, modifier: Modifier) {
    val colours = Zuhause.colours
    val fill by animateColorAsState(
        if (isSelected) colours.accent else colours.surfaceMuted,
        Motion.state(),
        label = "fill",
    )
    val ink by animateColorAsState(if (isSelected) colours.onAccent else colours.ink, Motion.state(), label = "ink")
    Box(
        modifier =
        modifier
            .semantics { this.selected = isSelected }
            .tappable(onTap = onTap, role = Role.RadioButton)
            .background(color = fill, shape = RoundedCornerShape(Radii.segment))
            .padding(vertical = Spacing.segmentVertical, horizontal = Spacing.buttons),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = option, style = Zuhause.type.chip, colour = ink, align = TextAlign.Center)
    }
}

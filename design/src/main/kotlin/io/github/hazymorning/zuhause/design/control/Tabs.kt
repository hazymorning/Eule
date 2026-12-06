package io.github.hazymorning.zuhause.design.control

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.design.theme.Enclosed
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.concentric
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * One of a few [options] as tabs: one quiet box, a control's face, split into equal parts, at most [columns] to a row,
 * and the [selected] part in the accent, its words in the ink on it; the others' words recede. The box holds the
 * options together, so they read as tabs. Tapped, the accent moves to the chosen part as it leaves the one before, and
 * it ticks. When a word of an option would not fit its part, as at a large font scale, the options stand one under the
 * other in the box.
 */
@Composable
public fun Tabs(
    options: List<String>,
    selected: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = options.size,
) {
    val haptics = rememberHaptics()
    val measurer = rememberTextMeasurer()
    val style = Zuhause.type.label
    val radius = concentric(Radii.key)
    val perRow = columns.coerceIn(1, options.size.coerceAtLeast(1))
    BoxWithConstraints(
        modifier =
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(radius))
            .background(Zuhause.controlFace)
            .selectableGroup(),
    ) {
        val direction = LocalLayoutDirection.current
        val pill = Spacing.pill
        val share = maxWidth / perRow - pill.calculateLeftPadding(direction) - pill.calculateRightPadding(direction)
        val widest = options.flatMap { it.split(' ') }.maxOfOrNull { measurer.measure(it, style).size.width } ?: 0
        val isStacked = widest > with(LocalDensity.current) { share.roundToPx() }
        val tab = @Composable { index: Int, tabModifier: Modifier ->
            Tab(option = options[index], isSelected = index == selected, modifier = tabModifier) {
                if (index != selected) {
                    haptics.tick()
                    onSelect(index)
                }
            }
        }
        // A part reaches the box's edge, so the chosen one takes the box's own corner.
        Enclosed(radius = radius, inset = 0.dp) {
            if (isStacked) {
                Column { options.indices.forEach { tab(it, Modifier.fillMaxWidth()) } }
            } else {
                Column {
                    options.indices.chunked(perRow).forEach { row ->
                        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                            row.forEach { tab(it, Modifier.weight(1f).fillMaxHeight()) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Tab(option: String, isSelected: Boolean, modifier: Modifier, onTap: () -> Unit) {
    val colours = Zuhause.colours
    val press by animateFloatAsState(if (isSelected) 1f else 0f, Motion.state(), label = "press")
    val ink by animateColorAsState(
        if (isSelected) colours.onAccent else colours.textSecondary,
        Motion.state(),
        label = "ink",
    )
    val shape = RoundedCornerShape(concentric(Radii.key))
    Box(
        modifier =
        modifier
            .heightIn(min = Sizes.key)
            .semantics { this.selected = isSelected }
            .tappable(onTap = onTap, role = Role.Tab)
            .background(colours.accent.copy(alpha = press), shape)
            .padding(Spacing.pill),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = option,
            style = Zuhause.type.label,
            colour = ink,
            align = TextAlign.Center,
        )
    }
}

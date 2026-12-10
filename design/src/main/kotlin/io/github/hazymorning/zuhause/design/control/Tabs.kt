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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.rounded
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * One of a few [options] as tabs: one quiet box, a control's face, split into equal parts, at most [columns] to a row,
 * each as tall as every control ([Sizes.control]), and the [selected] part marked, its words in the ink on it; the
 * others' words recede. The mark is the accent where the choice is on, as every choice of a setting is; where it
 * switches a device off, such as a thermostat's Off, the choice is not [isActive] and its mark is the third ink, faint,
 * so that nothing on a sheet stands in the accent while its device is off. Tabs that choose something of a device that
 * is off, as a lamp's colour while the lamp is off ([isOff]), recede with its other controls ([Alphas.off]), their mark
 * faint as well, and still take a touch. The box holds the options together, so they read as tabs. Tapped, the mark
 * moves to the chosen part as it leaves the one before, and it ticks. When an option would not fit its part on one
 * line, as on a narrow phone or at a large font scale, the options stand one under the other in the box, as keys do, so
 * that every part keeps a control's height.
 */
@Composable
public fun Tabs(
    options: List<String>,
    selected: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = options.size,
    isActive: Boolean = true,
    isOff: Boolean = false,
) {
    val haptics = rememberHaptics()
    val presence = rememberPresence(isActive = !isOff)
    val measurer = rememberTextMeasurer()
    val style = Zuhause.type.body
    val radius = Radii.control
    val perRow = columns.coerceIn(1, options.size.coerceAtLeast(1))
    BoxWithConstraints(
        modifier =
        modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = presence.value }
            .clip(rounded(radius))
            .background(Zuhause.controlFace)
            .selectableGroup(),
    ) {
        val direction = LocalLayoutDirection.current
        val pill = Spacing.pill
        val share = maxWidth / perRow - pill.calculateLeftPadding(direction) - pill.calculateRightPadding(direction)
        val widest = options.maxOfOrNull { measurer.measure(it, style).size.width } ?: 0
        val isStacked = widest > with(LocalDensity.current) { share.roundToPx() }
        val tab = @Composable { index: Int, tabModifier: Modifier ->
            val isMarked = isActive && !isOff
            Tab(option = options[index], isSelected = index == selected, isActive = isMarked, modifier = tabModifier) {
                if (index != selected) {
                    haptics.tick()
                    onSelect(index)
                }
            }
        }
        // The chosen part reaches the box's edge and takes its corner, a control's.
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

@Composable
private fun Tab(option: String, isSelected: Boolean, isActive: Boolean, modifier: Modifier, onTap: () -> Unit) {
    val colours = Zuhause.colours
    val press by animateFloatAsState(if (isSelected) 1f else 0f, Motion.state(), label = "press")
    val mark by animateColorAsState(
        if (isActive) colours.accent else colours.textTertiary.copy(alpha = Alphas.idleFill),
        Motion.state(),
        label = "mark",
    )
    val ink by animateColorAsState(
        when {
            !isSelected -> colours.textSecondary
            isActive -> colours.onAccent
            else -> colours.textPrimary
        },
        Motion.state(),
        label = "ink",
    )
    val shape = rounded(Radii.control)
    Box(
        modifier =
        modifier
            .heightIn(min = Sizes.control)
            .semantics { this.selected = isSelected }
            .tappable(onTap = onTap, role = Role.Tab)
            .background(mark.copy(alpha = mark.alpha * press), shape)
            .padding(Spacing.pill),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = option,
            style = Zuhause.type.body,
            colour = ink,
            align = TextAlign.Center,
        )
    }
}

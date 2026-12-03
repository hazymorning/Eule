package io.github.hazymorning.zuhause.design.control

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.raisedBy
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * One of a few [options] as tabs: one quiet box split into equal parts, and the [selected] part raised off it, white in
 * the light theme and a step lighter in the dark one, as an active surface is. It lies 4 dp inside the box's edge, its
 * corners as much rounder than its own, so the two curves run side by side. Tapped, the chosen part rises as the one
 * before settles, and it ticks. When a word of an option would not fit its part, as at a large font scale, the options
 * stand one under the other in the box.
 */
@Composable
public fun Tabs(options: List<String>, selected: Int?, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val haptics = rememberHaptics()
    val measurer = rememberTextMeasurer()
    val style = Zuhause.type.label
    BoxWithConstraints(
        modifier =
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radii.key))
            .background(Zuhause.colours.fill)
            .selectableGroup(),
    ) {
        val share = maxWidth / options.size - (Spacing.m + TAB_INSET) * 2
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
        if (isStacked) {
            Column { options.indices.forEach { tab(it, Modifier.fillMaxWidth()) } }
        } else {
            Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                options.indices.forEach { tab(it, Modifier.weight(1f).fillMaxHeight()) }
            }
        }
    }
}

// A tab's part of the box: the whole of it takes the tap, and its chosen face lies [TAB_INSET] inside it.
@Composable
private fun Tab(option: String, isSelected: Boolean, modifier: Modifier, onTap: () -> Unit) {
    val colours = Zuhause.colours
    val lift by animateFloatAsState(if (isSelected) 1f else 0f, Motion.state(), label = "lift")
    val ink by animateColorAsState(if (isSelected) colours.ink else colours.inkSecondary, Motion.state(), label = "ink")
    Box(
        modifier =
        modifier
            .semantics { this.selected = isSelected }
            .tappable(onTap = onTap, role = Role.Tab)
            .padding(TAB_INSET)
            .chosenFace(lift = lift, shape = RoundedCornerShape(Radii.key - TAB_INSET))
            .heightIn(min = Sizes.key)
            .padding(horizontal = Spacing.m, vertical = Spacing.s),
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

// The chosen part's face as far as it has risen ([lift], 0 to 1): its colour, and with it its shadow in the light
// theme or its fine edge in the dark one, so that neither shows on a part not chosen.
@Composable
private fun Modifier.chosenFace(lift: Float, shape: Shape): Modifier {
    if (lift == 0f) return this
    val colours = Zuhause.colours
    val face = colours.chosen.copy(alpha = colours.chosen.alpha * lift)
    if (!colours.isDark) return raisedBy(raise = lift, face = face, shape = shape)
    return background(face, shape).border(Sizes.hairline, colours.edge.copy(alpha = colours.edge.alpha * lift), shape)
}

// How far inside the box the chosen part lies.
private val TAB_INSET = Spacing.xs

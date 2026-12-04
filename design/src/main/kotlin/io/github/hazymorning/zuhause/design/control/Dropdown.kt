package io.github.hazymorning.zuhause.design.control

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.settings.LocalIsLastRow
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.concentric
import io.github.hazymorning.zuhause.design.theme.tappable
import kotlinx.coroutines.delay

/**
 * One of several [options] in a quiet field, as Tabs has its box: the [selected] one, and a chevron at the end. A tap
 * unfolds the options right in the field, under the chosen one, and the field grows with them, as does the sheet or
 * the page around it; the chosen option has a check. A tap on an option chooses it and folds them away, as another
 * tap on the field does. [label] names the choice for TalkBack. While none is chosen, the field shows [placeholder] in
 * the muted ink.
 */
@Composable
public fun Dropdown(
    options: List<String>,
    selected: Int?,
    onSelect: (Int) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
) {
    val colours = Zuhause.colours
    val shape = RoundedCornerShape(concentric(Radii.key))
    val chosen = selected?.let(options::getOrNull)
    Unfolding(options = options, selected = selected, onSelect = onSelect) { isOpen, toggle, unfolded ->
        Column(modifier = modifier.fillMaxWidth().clip(shape).background(Zuhause.controlFace)) {
            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = Sizes.key)
                    .choice(label = label, chosen = chosen, isOpen = isOpen, onToggle = toggle)
                    .padding(start = Spacing.l, end = Spacing.m, top = Spacing.s, bottom = Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                Text(
                    text = chosen ?: placeholder,
                    style = Zuhause.type.body,
                    colour = if (chosen != null) colours.textPrimary else colours.textSecondary,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                Chevron(isOpen = isOpen)
            }
            unfolded(Modifier.padding(bottom = Spacing.xs))
        }
    }
}

/**
 * A settings row that chooses one of several [options]: the muted [label] at the start, the [selected] option in ink
 * and a chevron at the end, or the muted [placeholder] while none is chosen. A tap unfolds the options right under the
 * row in a quiet box, which pushes down what lies under it and grows the sheet or the page around it, as Dropdown's
 * field does; the chosen option has a check, and a tap on one chooses it and folds them away.
 */
@Composable
public fun DropdownRow(
    label: String,
    options: List<String>,
    selected: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
) {
    val colours = Zuhause.colours
    val chosen = selected?.let(options::getOrNull)
    // The last row of a group right on a sheet ends on its words, and its options under them.
    val isLast = LocalIsLastRow.current
    val shape = RoundedCornerShape(concentric(Radii.key))
    Unfolding(options = options, selected = selected, onSelect = onSelect) { isOpen, toggle, unfolded ->
        Column(modifier = modifier.fillMaxWidth()) {
            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (isLast) 0.dp else Sizes.touch)
                    .choice(label = label, chosen = chosen, isOpen = isOpen, onToggle = toggle)
                    .padding(top = Spacing.m, bottom = if (isLast) 0.dp else Spacing.m),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                Text(
                    text = label,
                    style = Zuhause.type.body,
                    colour = colours.textSecondary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = chosen ?: placeholder,
                    style = Zuhause.type.body,
                    colour = if (chosen != null) colours.textPrimary else colours.textSecondary,
                )
                Chevron(isOpen = isOpen)
            }
            unfolded(
                Modifier
                    .padding(top = if (isLast) Spacing.m else 0.dp, bottom = if (isLast) 0.dp else Spacing.m)
                    .clip(shape)
                    .background(Zuhause.controlFace)
                    .padding(vertical = Spacing.xs),
            )
        }
    }
}

// What unfolds the options: [content] lays out the field, given whether the options are open, a way to open or fold
// them, and the options themselves, to place under the field with a modifier of its own. Once open, the field and
// its options come into view where they scroll, such as at a sheet's foot.
@Composable
private fun Unfolding(
    options: List<String>,
    selected: Int?,
    onSelect: (Int) -> Unit,
    content: @Composable (isOpen: Boolean, toggle: () -> Unit, unfolded: @Composable (Modifier) -> Unit) -> Unit,
) {
    val haptics = rememberHaptics()
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val sight = remember { BringIntoViewRequester() }
    LaunchedEffect(isOpen) {
        if (isOpen) {
            delay(UNFOLD_MILLIS)
            sight.bringIntoView()
        }
    }
    val choose = { index: Int ->
        isOpen = false
        if (index != selected) {
            haptics.tick()
            onSelect(index)
        }
    }
    Column(modifier = Modifier.bringIntoViewRequester(sight)) {
        content(isOpen, { isOpen = !isOpen }) { modifier ->
            AnimatedVisibility(
                visible = isOpen,
                enter = expandVertically(Motion.fold, expandFrom = Alignment.Top) + fadeIn(Motion.fade()),
                exit = shrinkVertically(Motion.fold, shrinkTowards = Alignment.Top) + fadeOut(Motion.fade()),
            ) {
                Options(options = options, selected = selected, onChoose = choose, modifier = modifier)
            }
        }
    }
}

// The whole of a field or row as one target, which TalkBack reads as its label and the option chosen, and which it
// can unfold and fold.
@Composable
private fun Modifier.choice(label: String, chosen: String?, isOpen: Boolean, onToggle: () -> Unit): Modifier =
    semantics(mergeDescendants = true) {
        contentDescription = label
        if (chosen != null) stateDescription = chosen
        if (isOpen) {
            collapse {
                onToggle()
                true
            }
        } else {
            expand {
                onToggle()
                true
            }
        }
    }.tappable(onTap = onToggle, role = Role.DropdownList)

// The chevron at a field's end, turning to point up while its options are open.
@Composable
private fun Chevron(isOpen: Boolean) {
    val turn by animateFloatAsState(if (isOpen) HALF_TURN else 0f, Motion.state(), label = "chevron")
    GlyphIcon(
        glyph = Glyph.ChevronDown,
        tint = Zuhause.colours.textSecondary,
        size = Sizes.iconSmall,
        modifier = Modifier.rotate(turn),
    )
}

// The options one under the other, each as tall as a key, the chosen one with a check in the accent.
@Composable
private fun Options(options: List<String>, selected: Int?, onChoose: (Int) -> Unit, modifier: Modifier) {
    val colours = Zuhause.colours
    Column(modifier = modifier.fillMaxWidth().selectableGroup()) {
        options.forEachIndexed { index, option ->
            val isChosen = index == selected
            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = Sizes.key)
                    .semantics { this.selected = isChosen }
                    .tappable(onTap = { onChoose(index) }, role = Role.RadioButton)
                    .padding(horizontal = Spacing.l, vertical = Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                Text(text = option, style = Zuhause.type.body, colour = colours.textPrimary, modifier = Modifier.weight(1f))
                if (isChosen) GlyphIcon(glyph = Glyph.Check, tint = colours.accent, size = Sizes.iconSmall)
            }
        }
    }
}

private const val HALF_TURN = 180f

// How long the options take to unfold, after which they are brought into view whole.
private const val UNFOLD_MILLIS = 220L

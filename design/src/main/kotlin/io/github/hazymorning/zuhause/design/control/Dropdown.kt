package io.github.hazymorning.zuhause.design.control

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectableGroup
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
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.rounded
import io.github.hazymorning.zuhause.design.theme.tappable
import kotlinx.coroutines.delay

/**
 * One of several [options] in a quiet field, as Tabs has its box, as tall as every control: the [selected] one, and a
 * chevron at the end. A tap unfolds the options right in the field, under the chosen one, each as tall as the field,
 * and the field grows with them, as does the sheet or the page around it; the chosen option has a check in the accent
 * at the end, where the chevron stands. A tap on an option chooses it and folds them away, as another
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
    val shape = rounded(Radii.control)
    val chosen = selected?.let(options::getOrNull)
    Unfolding(options = options, chosen = setOfNotNull(selected), onChoose = onSelect) { isOpen, toggle, unfolded ->
        Column(modifier = modifier.fillMaxWidth().clip(shape).background(Zuhause.controlFace)) {
            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = Sizes.control)
                    .choice(label = label, chosen = chosen, isOpen = isOpen, onToggle = toggle)
                    .padding(horizontal = Zuhause.inset, vertical = Spacing.row),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.related),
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
            unfolded(Modifier.padding(horizontal = Zuhause.inset))
        }
    }
}

/**
 * A settings row that chooses one of several [options]: the muted [label] at the start, the [selected] option in ink, a
 * step heavier, as a row's value is, and a chevron at the end, or the muted [placeholder] while none is chosen; where
 * the label and the option do not fit on one line, as at a large font scale, the option stands under the label, as a
 * settings row's value does. A tap unfolds the options right under the row, on the group's face, each a row as tall as
 * every row, which pushes down what lies under it and grows the sheet or the page around it, as Dropdown's field does;
 * the chosen option has a check in the accent at the end, under the chevron, and a tap on one chooses it and folds them
 * away.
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
    val chosen = selected?.let(options::getOrNull)
    Unfolding(options = options, chosen = setOfNotNull(selected), onChoose = onSelect) { isOpen, toggle, unfolded ->
        UnfoldingRow(label = label, chosen = chosen, placeholder = placeholder, isOpen, toggle, unfolded, modifier)
    }
}

/**
 * A settings row that chooses one or more of several [options], as the row that chooses one does: the muted [label]
 * at the start, the [summary] of those [chosen] in ink and a chevron at the end. A tap unfolds the options under the
 * row, each with a check while chosen, and a tap on one takes it in or out ([onToggle]) and leaves them open, until
 * another tap on the row folds them away. The last one chosen stays in: a tap on it only buzzes.
 */
@Composable
public fun DropdownRow(
    label: String,
    options: List<String>,
    chosen: Set<Int>,
    summary: String,
    onToggle: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Unfolding(options = options, chosen = chosen, onChoose = onToggle, isMany = true) { isOpen, toggle, unfolded ->
        UnfoldingRow(label = label, chosen = summary, placeholder = "", isOpen, toggle, unfolded, modifier)
    }
}

/**
 * A settings row that unfolds what changes it right under itself, as a menu's row unfolds its options: the muted
 * [label] at the start, what it holds now in ink at the end, its [value] or its [glyph], and the chevron, such as a
 * symbol over the symbols to choose from. A tap on the row unfolds [content] under it, on the group's face, and folds
 * it away again ([onToggle]), as [isOpen] says; once open, it comes into view where it scrolls.
 */
@Composable
public fun UnfoldsRow(
    label: String,
    isOpen: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    value: String? = null,
    glyph: Glyph? = null,
    content: @Composable () -> Unit,
) {
    val sight = remember { BringIntoViewRequester() }
    LaunchedEffect(isOpen) {
        if (isOpen) {
            delay(UNFOLD_MILLIS)
            sight.bringIntoView()
        }
    }
    UnfoldingRow(
        label = label,
        chosen = value,
        placeholder = "",
        isOpen = isOpen,
        toggle = onToggle,
        unfolded = {
            AnimatedVisibility(
                visible = isOpen,
                enter = expandVertically(Motion.fold, expandFrom = Alignment.Top) + fadeIn(Motion.fade()),
                exit = shrinkVertically(Motion.fold, shrinkTowards = Alignment.Top) + fadeOut(Motion.fade()),
            ) {
                Box(modifier = Modifier.fillMaxWidth().padding(bottom = Spacing.row)) { content() }
            }
        },
        modifier = modifier.bringIntoViewRequester(sight),
        glyph = glyph,
    )
}

// A settings row's face and its options under it: the muted [label] at the start, then the [chosen] option in ink, or
// its [glyph], or the muted [placeholder] without one, beside the label where both fit and else under it
// ([SideOrStacked]), and the chevron at the end.
@Composable
private fun UnfoldingRow(
    label: String,
    chosen: String?,
    placeholder: String,
    isOpen: Boolean,
    toggle: () -> Unit,
    unfolded: @Composable (Modifier) -> Unit,
    modifier: Modifier,
    glyph: Glyph? = null,
) {
    val colours = Zuhause.colours
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = Sizes.control)
                .choice(label = label, chosen = chosen, isOpen = isOpen, onToggle = toggle),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.item),
        ) {
            SideOrStacked(
                modifier = Modifier.weight(1f),
                room = Spacing.related,
                start = { Text(text = label, style = Zuhause.type.body, colour = colours.textSecondary) },
                end = {
                    if (glyph != null) {
                        GlyphIcon(glyph = glyph, tint = colours.textPrimary, size = Sizes.iconSmall)
                    } else {
                        Text(
                            text = chosen ?: placeholder,
                            style = if (chosen != null) Zuhause.type.value else Zuhause.type.body,
                            colour = if (chosen != null) colours.textPrimary else colours.textSecondary,
                        )
                    }
                },
            )
            Chevron(isOpen = isOpen)
        }
        unfolded(Modifier)
    }
}

// What unfolds the options: [content] lays out the field, given whether the options are open, a way to open or fold
// them, and the options themselves, to place under the field with a modifier of its own. A tap on an option chooses
// it and folds them away, or, where [isMany], takes it in or out of those [chosen] and leaves them open, the last one
// staying in. Once open, the field and its options come into view where they scroll, such as at a sheet's foot.
@Composable
private fun Unfolding(
    options: List<String>,
    chosen: Set<Int>,
    onChoose: (Int) -> Unit,
    isMany: Boolean = false,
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
    val choose: (Int) -> Unit = { index ->
        if (!isMany) isOpen = false
        when {
            isMany && chosen == setOf(index) -> haptics.reject()
            isMany || index !in chosen -> {
                haptics.tick()
                onChoose(index)
            }
        }
    }
    Column(modifier = Modifier.bringIntoViewRequester(sight)) {
        content(isOpen, { isOpen = !isOpen }) { modifier ->
            AnimatedVisibility(
                visible = isOpen,
                enter = expandVertically(Motion.fold, expandFrom = Alignment.Top) + fadeIn(Motion.fade()),
                exit = shrinkVertically(Motion.fold, shrinkTowards = Alignment.Top) + fadeOut(Motion.fade()),
            ) {
                Options(options = options, chosen = chosen, isMany = isMany, onChoose = choose, modifier = modifier)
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

// The options one under the other, each as tall as every control, those chosen with a check in the accent at their end:
// one to choose, as TalkBack reads a radio button, or, where [isMany], each to take in or out, as it reads a checkbox.
@Composable
private fun Options(
    options: List<String>,
    chosen: Set<Int>,
    isMany: Boolean,
    onChoose: (Int) -> Unit,
    modifier: Modifier,
) {
    val colours = Zuhause.colours
    Column(modifier = modifier.fillMaxWidth().then(if (isMany) Modifier else Modifier.selectableGroup())) {
        options.forEachIndexed { index, option ->
            val isChosen = index in chosen
            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = Sizes.control)
                    .semantics {
                        if (isMany) toggleableState = ToggleableState(isChosen) else selected = isChosen
                    }.tappable(onTap = { onChoose(index) }, role = if (isMany) Role.Checkbox else Role.RadioButton)
                    .padding(vertical = Spacing.row),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.related),
            ) {
                Text(
                    text = option,
                    style = Zuhause.type.body,
                    colour = colours.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                if (isChosen) GlyphIcon(glyph = Glyph.Check, tint = colours.accent, size = Sizes.iconSmall)
            }
        }
    }
}

private const val HALF_TURN = 180f

// How long the options take to unfold, after which they are brought into view whole.
private const val UNFOLD_MILLIS = 220L

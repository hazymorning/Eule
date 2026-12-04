package io.github.hazymorning.zuhause.design.control

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.concentric
import io.github.hazymorning.zuhause.design.theme.floating
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * One of several [options] in a quiet field, as Tabs has its box: the [selected] one, and a chevron at the end. A tap
 * opens the options in a menu that floats under the field, as wide as it, or over it where the screen ends below; the
 * chosen one has a check. A tap on an option chooses it and closes the menu, as a tap beside it or Back closes it.
 * [label] names the choice for TalkBack. A long list scrolls in the menu. While none is chosen, the field shows
 * [placeholder] in the muted ink.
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
    Opener(options = options, selected = selected, onSelect = onSelect) { width, open ->
        Row(
            modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = Sizes.key)
                .onSizeChanged { width(it.width) }
                .clip(shape)
                .background(Zuhause.controlFace)
                .choice(label = label, chosen = selected?.let(options::getOrNull), onOpen = open)
                .padding(start = Spacing.l, end = Spacing.m, top = Spacing.s, bottom = Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            val chosen = selected?.let(options::getOrNull)
            Text(
                text = chosen ?: placeholder,
                style = Zuhause.type.body,
                colour = if (chosen != null) colours.textPrimary else colours.textSecondary,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            GlyphIcon(glyph = Glyph.ChevronDown, tint = colours.textSecondary, size = Sizes.iconSmall)
        }
    }
}

/**
 * A settings row that chooses one of several [options]: the muted [label] at the start, the [selected] option in ink
 * and a chevron at the end, or the muted [placeholder] while none is chosen. A tap opens the options in a menu under
 * the row, as Dropdown's.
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
    Opener(options = options, selected = selected, onSelect = onSelect) { width, open ->
        Row(
            modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = Sizes.touch)
                .onSizeChanged { width(it.width) }
                .choice(label = label, chosen = selected?.let(options::getOrNull), onOpen = open)
                .padding(vertical = Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Text(
                text = label,
                style = Zuhause.type.body,
                colour = colours.textSecondary,
                modifier = Modifier.weight(1f),
            )
            val chosen = selected?.let(options::getOrNull)
            Text(
                text = chosen ?: placeholder,
                style = Zuhause.type.body,
                colour = if (chosen != null) colours.textPrimary else colours.textSecondary,
            )
            GlyphIcon(glyph = Glyph.ChevronDown, tint = colours.textSecondary, size = Sizes.iconSmall)
        }
    }
}

// What opens the menu, given how wide it is and a way to open it, and the menu while it is open.
@Composable
private fun Opener(
    options: List<String>,
    selected: Int?,
    onSelect: (Int) -> Unit,
    content: @Composable (width: (Int) -> Unit, open: () -> Unit) -> Unit,
) {
    val haptics = rememberHaptics()
    var isOpen by remember { mutableStateOf(false) }
    var width by remember { mutableIntStateOf(0) }
    content({ width = it }, { isOpen = true })
    if (isOpen) {
        val gap = with(LocalDensity.current) { Spacing.xs.roundToPx() }
        Popup(
            popupPositionProvider = remember(gap) { BelowOrAbove(gap) },
            onDismissRequest = { isOpen = false },
            properties = PopupProperties(focusable = true),
        ) {
            Menu(
                options = options,
                selected = selected,
                width = with(LocalDensity.current) { width.toDp() },
                onSelect = { index ->
                    isOpen = false
                    if (index != selected) {
                        haptics.tick()
                        onSelect(index)
                    }
                },
            )
        }
    }
}

// The whole of an opener as one target, which TalkBack reads as its label and the option chosen.
@Composable
private fun Modifier.choice(label: String, chosen: String?, onOpen: () -> Unit): Modifier =
    semantics(mergeDescendants = true) {
        contentDescription = label
        if (chosen != null) stateDescription = chosen
    }.tappable(onTap = onOpen, role = Role.DropdownList)

@Composable
private fun Menu(options: List<String>, selected: Int?, width: Dp, onSelect: (Int) -> Unit) {
    val colours = Zuhause.colours
    val radius = concentric(Radii.card)
    val shape = RoundedCornerShape(radius)
    Column(
        modifier =
        Modifier
            .width(width)
            .heightIn(max = Sizes.key * MOST_SHOWN)
            .floating(shape = shape, face = colours.nav)
            .clip(shape)
            .verticalScroll(rememberScrollState())
            .selectableGroup()
            .padding(vertical = Spacing.xs),
    ) {
        options.forEachIndexed { index, option ->
            val isChosen = index == selected
            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = Sizes.key)
                    .semantics { this.selected = isChosen }
                    .tappable(onTap = { onSelect(index) }, role = Role.RadioButton)
                    .padding(horizontal = Spacing.l, vertical = Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                Text(
                    text = option,
                    style = if (isChosen) Zuhause.type.heading else Zuhause.type.body,
                    colour = colours.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                if (isChosen) GlyphIcon(glyph = Glyph.Check, tint = colours.accent, size = Sizes.iconSmall)
            }
        }
    }
}

// The menu under its field where it fits, else over it, at the field's start, kept on the screen.
private class BelowOrAbove(private val gap: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val below = anchorBounds.bottom + gap
        val above = anchorBounds.top - gap - popupContentSize.height
        val fitsBelow = below + popupContentSize.height <= windowSize.height
        val y = if (fitsBelow || above < 0) below.coerceAtMost(windowSize.height - popupContentSize.height) else above
        val x = anchorBounds.left.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
        return IntOffset(x, y.coerceAtLeast(0))
    }
}

// Past this many options the menu scrolls, half an option showing that there is more.
private const val MOST_SHOWN = 6.5f

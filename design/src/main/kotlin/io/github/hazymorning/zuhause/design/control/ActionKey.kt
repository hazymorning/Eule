package io.github.hazymorning.zuhause.design.control

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.concentric
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * A key that does something, its [glyph] and [label] side by side on a quiet face as wide as it is given: a blind's
 * Open, Stop and Close. Every key of a row looks alike, since each acts; a choice between options is [Tabs] instead.
 * The label wraps rather than shrinks.
 */
@Composable
public fun ActionKey(
    glyph: Glyph,
    label: String,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
) {
    val colours = Zuhause.colours
    Row(
        modifier =
        modifier
            .alpha(if (isEnabled) 1f else Alphas.disabled)
            .heightIn(min = Sizes.key)
            .tappable(onTap = onTap, isEnabled = isEnabled)
            .background(Zuhause.controlFace, RoundedCornerShape(concentric(Radii.key)))
            .padding(horizontal = Spacing.s, vertical = Spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(KEY_GAP, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlyphIcon(glyph = glyph, tint = colours.textPrimary, size = Sizes.iconSmall)
        Text(text = label, style = Zuhause.type.label, colour = colours.textPrimary, align = TextAlign.Center)
    }
}

/** One key of [ActionKeys]: its [glyph] and [label], and what a tap on it does. */
public data class KeyAction(public val glyph: Glyph, public val label: String, public val onTap: () -> Unit)

/**
 * [actions] in rows of at most [columns] [ActionKey]s, the keys of a row sharing its width equally and as tall as
 * each other, such as a blind's Open, Stop and Close. When a word of a label would not fit its key, as at a large font
 * scale, the keys stand one under the other instead, each as wide as the row, so that no word breaks.
 */
@Composable
public fun ActionKeys(
    actions: List<KeyAction>,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    columns: Int = actions.size,
) {
    val measurer = rememberTextMeasurer()
    val style = Zuhause.type.label
    val perRow = columns.coerceIn(1, actions.size.coerceAtLeast(1))
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val key = (maxWidth - Spacing.m * (perRow - 1)) / perRow
        val room = key - Spacing.s * 2 - Sizes.iconSmall - KEY_GAP
        val widest = actions.flatMap { it.label.split(' ') }.maxOfOrNull { measurer.measure(it, style).size.width } ?: 0
        val isStacked = widest > with(LocalDensity.current) { room.roundToPx() }
        val actionKey = @Composable { action: KeyAction, keyModifier: Modifier ->
            ActionKey(action.glyph, action.label, action.onTap, keyModifier, isEnabled)
        }
        if (isStacked) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                actions.forEach { actionKey(it, Modifier.fillMaxWidth()) }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                actions.chunked(perRow).forEach { row ->
                    Row(
                        modifier = Modifier.height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
                    ) {
                        row.forEach { actionKey(it, Modifier.weight(1f).fillMaxHeight()) }
                    }
                }
            }
        }
    }
}

// Between a key's sign and its label.
private val KEY_GAP = Spacing.xs + Spacing.xxs

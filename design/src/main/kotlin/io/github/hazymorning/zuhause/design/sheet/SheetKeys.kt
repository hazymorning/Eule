package io.github.hazymorning.zuhause.design.sheet

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.control.HoldButton
import io.github.hazymorning.zuhause.design.control.WideButton
import io.github.hazymorning.zuhause.design.control.keyFace
import io.github.hazymorning.zuhause.design.control.keyInk
import io.github.hazymorning.zuhause.design.control.pendingRing
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.rounded
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * What a sheet is for, right under its head and across it, the same place on every sheet: a robot vacuum's Start, a
 * scene's Activate, a lock's or a garage door's hold, or the keys of a blind. One action stands in its words across the
 * sheet, as a wide button in the accent, the sheet's one main action, or one that runs once held where it needs a
 * hold; two or three share the width alike, each its glyph alone on a control's face, in the order they belong
 * together: Open, Stop and Shut. At most [Counts.sheetActions].
 */
@Composable
public fun MainKeys(actions: List<SheetAction>, modifier: Modifier = Modifier) {
    require(actions.size in 1..Counts.sheetActions) { "A sheet leads with one to ${Counts.sheetActions} keys" }
    val only = actions.singleOrNull()
    if (only != null) {
        WordKey(action = only, modifier = modifier.fillMaxWidth(), isMain = true)
        return
    }
    Row(
        modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(Spacing.related),
    ) {
        actions.forEach { action -> GlyphKey(action = action, modifier = Modifier.weight(1f).fillMaxHeight()) }
    }
}

/**
 * Keys side by side, each its glyph alone on a face a touch wide and tall, a related gap apart: a device's further
 * actions at the end of its sheet's foot ([SheetFoot.Keys]).
 */
@Composable
public fun GlyphKeys(actions: List<SheetAction>, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.related)) {
        actions.forEach { action -> GlyphKey(action = action, modifier = Modifier.size(Sizes.touch)) }
    }
}

// One action in its words, across what it is given: a wide button, or one that runs once held where it needs a hold;
// in the accent where it is what the sheet is for or the answer that goes ahead ([isMain]), else in the accent while
// what it changes is on.
@Composable
internal fun WordKey(action: SheetAction, modifier: Modifier, isMain: Boolean = false) {
    if (action.needsHold) {
        HoldButton(
            label = action.text,
            onHeld = action.onTap,
            modifier = modifier,
            isOn = isMain || action.isOn,
            isEnabled = action.isEnabled,
        )
    } else {
        WideButton(
            text = action.text,
            onTap = action.onTap,
            modifier = modifier,
            isOn = isMain || action.isOn,
            isPending = action.isPending,
            isEnabled = action.isEnabled,
        )
    }
}

// One action among keys that share a row: its glyph in the middle of its face, a ring turning around it while it is
// pending, as around a round button.
@Composable
private fun GlyphKey(action: SheetAction, modifier: Modifier) {
    val glyph = checkNotNull(action.glyph) { "A key that shares a row shows its glyph: ${action.text}" }
    check(!action.needsHold) { "A key that needs a hold stands alone, in its words: ${action.text}" }
    val face by animateColorAsState(keyFace(action.isOn), Motion.state(), label = "face")
    val ink by animateColorAsState(keyInk(action.isOn), Motion.state(), label = "ink")
    Box(
        modifier =
        modifier
            .heightIn(min = Sizes.touch)
            .pendingRing(isPending = action.isPending, colour = Zuhause.colours.textSecondary, corner = Radii.control)
            .alpha(if (action.isEnabled) 1f else Alphas.disabled)
            .tappable(onTap = action.onTap, isEnabled = action.isEnabled && !action.isPending)
            .semantics { contentDescription = action.text }
            .background(face, rounded(Radii.control)),
        contentAlignment = Alignment.Center,
    ) {
        GlyphIcon(glyph = glyph, tint = ink)
    }
}

package io.github.hazymorning.zuhause.design.sheet

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.control.HoldButton
import io.github.hazymorning.zuhause.design.control.WideButton
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing

/**
 * Keys alike across a sheet, as one of its controls: each in its words on a control's face, as tall as every control,
 * side by side where their words fit, else one under the other ([KeysAcross]), in the order they belong together, such
 * as a blind's Open, Stop and Shut. At most [Counts.sheetActions]. What a sheet is there for is no such key: it stands
 * in its words at the sheet's foot, in the accent ([SheetFoot.Actions]).
 */
@Composable
public fun KeysAlike(actions: List<SheetAction>, modifier: Modifier = Modifier) {
    require(actions.size in 2..Counts.sheetActions) { "Keys alike are two to ${Counts.sheetActions}" }
    KeysAcross(actions = actions, modifier = modifier) { action -> WordKey(action = action, modifier = Modifier) }
}

/**
 * Keys side by side across the sheet, sharing its width alike, a control's gap apart ([ControlGap]), as keys of one
 * group, and all as tall as the tallest, where the words of each fit its share on one line, those of a key that can
 * wait ([SheetAction.canWait]) with room for the ring that turns beside them; else each across the width, one under the
 * other, as far apart. So no word of a key breaks and no key stands squeezed beside another, as at a large font on a
 * narrow phone, and the keys do not move when a ring shows. Either way they keep their order, so that the last, such as
 * the answer that goes ahead, stands last.
 */
@Composable
internal fun KeysAcross(
    actions: List<SheetAction>,
    modifier: Modifier = Modifier,
    key: @Composable (SheetAction) -> Unit,
) {
    val content = @Composable { actions.forEach { action -> key(action) } }
    Layout(content = content, modifier = modifier.fillMaxWidth()) { keys, limits ->
        val width = limits.maxWidth
        val gap = ControlGap.roundToPx()
        val ring = (Sizes.iconSmall + Spacing.related).roundToPx()
        val count = keys.size
        val share = if (count == 0) width else (width - gap * (count - 1)) / count
        val isSide =
            keys.indices.all { index ->
                val action = actions[index]
                val room = if (action.canWait && !action.isPending) ring else 0
                keys[index].maxIntrinsicWidth(Constraints.Infinity) + room <= share
            }
        if (isSide) {
            val height = keys.maxOfOrNull { it.maxIntrinsicHeight(share) } ?: 0
            val placed =
                keys.mapIndexed { index, measurable ->
                    val keyWidth = if (index == count - 1) width - (share + gap) * (count - 1) else share
                    measurable.measure(Constraints.fixed(width = keyWidth, height = height))
                }
            layout(width, height) {
                var x = 0
                placed.forEach { placeable ->
                    placeable.placeRelative(x = x, y = 0)
                    x += placeable.width + gap
                }
            }
        } else {
            val placed = keys.map { it.measure(Constraints.fixedWidth(width)) }
            layout(width, placed.sumOf { it.height } + gap * (count - 1)) {
                var y = 0
                placed.forEach { placeable ->
                    placeable.placeRelative(x = 0, y = y)
                    y += placeable.height + gap
                }
            }
        }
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
            isMain = isMain,
            isOn = action.isOn,
            isPending = action.isPending,
            isEnabled = action.isEnabled,
        )
    }
}

package io.github.hazymorning.zuhause.design.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.theme.Spacing

/**
 * What a sheet does at its foot, under all it shows, where it does anything there: answers or keys, never both. No
 * sheet has a key that only closes it, which a pull down, a tap beside it and the back gesture do.
 */
@Immutable
public sealed interface SheetFoot {
    /**
     * One or two actions in their words across the sheet, the one that goes ahead last and in the accent, the other on
     * a control's face: a question's answers, such as Discard and Keep; a form's, such as Create; or what a list does as
     * a whole, such as Dismiss all.
     */
    public class Answers(public val actions: List<SheetAction>) : SheetFoot {
        init {
            require(actions.size in 1..2) { "A sheet answers in one or two words" }
        }
    }

    /**
     * A device's further actions, each its glyph alone ([GlyphKeys]), at the sheet's end under what its controls above
     * do, such as a robot vacuum's Dock and Locate. At most [Counts.sheetActions].
     */
    public class Keys(public val actions: List<SheetAction>) : SheetFoot {
        init {
            require(actions.size in 1..Counts.sheetActions) { "A sheet's foot holds 1 to ${Counts.sheetActions} keys" }
        }
    }
}

// The foot on the sheet's margin: answers sharing the width alike, a related gap apart, as tall as each other; keys at
// the end, where the language ends its lines.
@Composable
internal fun Foot(foot: SheetFoot) {
    val margin = Modifier.fillMaxWidth().padding(start = SheetMargin, end = SheetMargin, bottom = SheetMargin)
    when (foot) {
        is SheetFoot.Answers -> {
            Row(
                modifier = margin.height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(Spacing.related),
            ) {
                foot.actions.forEachIndexed { index, action ->
                    WordKey(
                        action = action,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        isMain = index == foot.actions.lastIndex,
                    )
                }
            }
        }

        is SheetFoot.Keys -> {
            Row(modifier = margin, horizontalArrangement = Arrangement.End) { GlyphKeys(actions = foot.actions) }
        }
    }
}

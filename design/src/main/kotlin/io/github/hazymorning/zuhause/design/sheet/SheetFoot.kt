package io.github.hazymorning.zuhause.design.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
 * What a sheet does, at its foot, under all it shows, where it does anything: answers, or a device's actions. The one
 * action the sheet is there for, or the answer that goes ahead, stands last and in the accent, every other on a
 * control's face, always in their words and sharing the width alike, never a small key at the side. No sheet has a key
 * that only closes it, which a pull down, a tap beside it and the back gesture do.
 */
@Immutable
public sealed interface SheetFoot {
    /**
     * One or two actions in their words across the sheet, the one that goes ahead last and in the accent, the other on
     * a control's face: a question's answers, such as Discard and Keep; a form's, such as Create; or what a list does
     * as a whole, such as Dismiss all.
     */
    public class Answers(public val actions: List<SheetAction>) : SheetFoot {
        init {
            require(actions.size in 1..2) { "A sheet answers in one or two words" }
        }
    }

    /**
     * What a device's sheet does: the action it is there for ([main]), across the sheet in the accent, such as a
     * scene's Activate, a robot vacuum's Start or a lock's hold; and over it its further actions ([others]), at most
     * [Counts.footActions], side by side in their words on a control's face, such as the vacuum's Dock and Locate.
     * Either may be missing, not both.
     */
    public class Actions(
        public val main: SheetAction?,
        public val others: List<SheetAction> = emptyList(),
    ) : SheetFoot {
        init {
            require(main != null || others.isNotEmpty()) { "A sheet's actions hold at least one" }
            require(others.size <= Counts.footActions) { "A sheet's foot holds at most ${Counts.footActions} others" }
        }
    }
}

// The foot on the sheet's margin: actions in their words, sharing the width alike, a related gap apart, as tall as each
// other; a device's further actions in a row over the one it is there for.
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

        is SheetFoot.Actions -> {
            Column(modifier = margin, verticalArrangement = Arrangement.spacedBy(Spacing.related)) {
                if (foot.others.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.related),
                    ) {
                        foot.others.forEach { action ->
                            WordKey(action = action, modifier = Modifier.weight(1f).fillMaxHeight())
                        }
                    }
                }
                foot.main?.let { action -> WordKey(action = action, modifier = Modifier.fillMaxWidth(), isMain = true) }
            }
        }
    }
}

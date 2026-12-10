package io.github.hazymorning.zuhause.design.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.Counts

/**
 * What a sheet does, at its foot, under all it shows, where it does anything: answers, or a device's actions. The one
 * action the sheet is there for, or the answer that goes ahead, stands last and in the accent, every other on a
 * control's face, always in their words, sharing the width alike, or one under the other where their words do not fit
 * side by side; never a small key at the side. No sheet has a key that only closes it, which a pull down, a tap beside
 * it and the back gesture do.
 */
@Immutable
public sealed interface SheetFoot {
    /**
     * One or two actions in their words, laid out as a device's actions are ([Actions]): the one that goes ahead last,
     * across the sheet in the accent, the other over it on a control's face: a question's answers, such as Discard and
     * Keep; a form's, such as Create; or what a list does as a whole, such as Dismiss all.
     */
    public class Answers(public val actions: List<SheetAction>) : SheetFoot {
        init {
            require(actions.size in 1..2) { "A sheet answers in one or two words" }
        }
    }

    /**
     * What a device's sheet does: the action it is there for ([main]), across the sheet in the accent, such as a
     * scene's Activate, a robot vacuum's Start or a lock's hold; and over it its further actions ([others]), at most
     * [Counts.footActions], in their words on a control's face, such as the vacuum's Dock and Locate.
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

// The foot on the sheet's margin, with the sheet's end under it ([SheetEnd]), one shape on every sheet: the further
// actions in their words, as tall as every control, side by side where their words fit and else one under the other
// ([KeysAcross]), over the one the sheet is there for, or the answer that goes ahead, across the sheet in the accent; a
// control's gap apart throughout, as the keys of one group.
@Composable
internal fun Foot(foot: SheetFoot) {
    val margin = Modifier.fillMaxWidth().padding(start = SheetMargin, end = SheetMargin, bottom = SheetEnd)
    val main =
        when (foot) {
            is SheetFoot.Answers -> foot.actions.last()
            is SheetFoot.Actions -> foot.main
        }
    val others =
        when (foot) {
            is SheetFoot.Answers -> foot.actions.dropLast(1)
            is SheetFoot.Actions -> foot.others
        }
    Column(modifier = margin, verticalArrangement = Arrangement.spacedBy(ControlGap)) {
        if (others.isNotEmpty()) {
            KeysAcross(actions = others) { action -> WordKey(action = action, modifier = Modifier) }
        }
        main?.let { action -> WordKey(action = action, modifier = Modifier.fillMaxWidth(), isMain = true) }
    }
}

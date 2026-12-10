package io.github.hazymorning.zuhause.edit

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.sheet.SheetAction
import io.github.hazymorning.zuhause.design.sheet.SheetFoot

/**
 * What a page of the edit sheet shows: the [glyph] of what it edits, such as a card's own, its title and subtitle, its
 * content under them, and at its foot what it does, in words: its [answers], where it asks something, such as whether
 * to reset, or takes a form, such as a new room's name, the one that goes ahead in the accent; else what it does
 * besides the changes that apply at once: the one action it is there for ([main]), in the accent, such as choosing a
 * room's picture, never taking something off, and its further [actions] over it, on a control's face, such as taking
 * a card off its page. A pull down, a tap beside the sheet or the back gesture cancels it, or closes it once what
 * changed has applied.
 */
internal data class EditPage(
    val title: String,
    val subtitle: String?,
    val glyph: Glyph = Glyph.Edit,
    val answers: List<SheetAction> = emptyList(),
    val main: SheetAction? = null,
    val actions: List<SheetAction> = emptyList(),
    val content: @Composable ColumnScope.() -> Unit = {},
) {
    /** Its foot: its [answers], else its [main] action and its further [actions], where it has any, else none. */
    val foot: SheetFoot?
        get() =
            when {
                answers.isNotEmpty() -> SheetFoot.Answers(answers)
                main != null || actions.isNotEmpty() -> SheetFoot.Actions(main = main, others = actions)
                else -> null
            }
}

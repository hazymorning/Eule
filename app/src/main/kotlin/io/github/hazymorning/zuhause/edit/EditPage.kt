package io.github.hazymorning.zuhause.edit

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.design.sheet.SheetAction
import io.github.hazymorning.zuhause.design.sheet.SheetFoot

/**
 * What a page of the edit sheet shows: its title and subtitle, its content under them, and at its foot its [answers]
 * in their words, where it asks something, such as whether to reset, or takes a form, such as a new room's name; a
 * pull down, a tap beside the sheet or the back gesture cancels it.
 */
internal data class EditPage(
    val title: String,
    val subtitle: String?,
    val answers: List<SheetAction> = emptyList(),
    val content: @Composable ColumnScope.() -> Unit,
) {
    /** Its foot: its [answers], where it has any, else none. */
    val foot: SheetFoot? get() = answers.takeIf { it.isNotEmpty() }?.let(SheetFoot::Answers)
}

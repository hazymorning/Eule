package io.github.hazymorning.zuhause.edit

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.design.sheet.SheetAction

/**
 * What a page of the edit sheet shows: its title and subtitle, its content under them, and at its foot its [actions],
 * over Cancel where it asks something ([isAsking]), such as whether to reset, else Close.
 */
internal data class EditPage(
    val title: String,
    val subtitle: String?,
    val actions: List<SheetAction> = emptyList(),
    val isAsking: Boolean = false,
    val content: @Composable ColumnScope.() -> Unit,
)

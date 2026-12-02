package io.github.hazymorning.zuhause.edit

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable

/** What a page of the edit sheet shows: its title and subtitle, and its content under them. */
internal data class EditPage(val title: String, val subtitle: String?, val content: @Composable ColumnScope.() -> Unit)

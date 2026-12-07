package io.github.hazymorning.zuhause.design.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.theme.Spacing

/**
 * A section of Settings or of one of its pages, on the page's margins: its [title] where it has one, with a text
 * [action] at its end where it offers one, then what it holds ([content]) [Spacing.heading] below it.
 */
@Composable
public fun SettingsSection(
    title: String?,
    action: String? = null,
    onAction: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier.padding(horizontal = Spacing.page),
        verticalArrangement = Arrangement.spacedBy(Spacing.heading),
    ) {
        if (title != null) SectionHeader(title = title, action = action, onAction = onAction)
        content()
    }
}

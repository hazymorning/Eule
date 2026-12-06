package io.github.hazymorning.zuhause.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.theme.Spacing

/**
 * A section of Settings or of one of its pages, on the page's margins: its [title] where it has one, then what it holds
 * ([content]) [Spacing.sectionTitle] below it.
 */
@Composable
internal fun SettingsSection(title: String?, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.padding(horizontal = Spacing.page),
        verticalArrangement = Arrangement.spacedBy(Spacing.sectionTitle),
    ) {
        if (title != null) SectionHeader(title = title)
        content()
    }
}

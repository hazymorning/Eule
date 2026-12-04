package io.github.hazymorning.zuhause.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.StepList
import io.github.hazymorning.zuhause.design.control.Tabs
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.settings.AccentChoice
import io.github.hazymorning.zuhause.design.settings.ListRow
import io.github.hazymorning.zuhause.design.settings.RowMark
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.theme.Accent
import io.github.hazymorning.zuhause.design.theme.Spacing

/**
 * How the app looks, on a page of its own from Settings, every choice in sight and applied at once: the theme as three
 * tabs, the accent as a row of discs with a colour of one's own behind the last, and the language as a list, each named
 * in its own language as Android's lists name them, the chosen one with a check.
 */
@Composable
fun AppearanceScreen(
    appearance: Appearance,
    accent: Accent,
    language: Language,
    onAppearance: (Appearance) -> Unit,
    onAccent: (Accent) -> Unit,
    onLanguage: (Language) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    StepList(
        title = stringResource(R.string.settings_appearance),
        contentPadding = contentPadding,
        modifier = modifier,
    ) {
        item {
            Section(title = stringResource(R.string.settings_theme)) {
                Tabs(
                    options = Appearance.entries.map { stringResource(it.title) },
                    selected = appearance.ordinal,
                    onSelect = { onAppearance(Appearance.entries[it]) },
                )
            }
        }
        item {
            Section(title = stringResource(R.string.settings_accent)) {
                SettingsGroup(
                    rows =
                    listOf {
                        AccentChoice(
                            selected = accent,
                            onSelect = onAccent,
                            modifier = Modifier.padding(vertical = Spacing.inset),
                        )
                    },
                )
            }
        }
        item {
            Section(title = stringResource(R.string.settings_language)) {
                SettingsGroup(
                    rows =
                    Language.entries.map { choice ->
                        @Composable {
                            ListRow(
                                title = stringResource(choice.title),
                                mark = if (choice == language) RowMark.Selected else RowMark.Unselected,
                                onTap = { onLanguage(choice) },
                            )
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.padding(horizontal = Spacing.page),
        verticalArrangement = Arrangement.spacedBy(Spacing.sectionTitle),
    ) {
        SectionHeader(title = title)
        content()
    }
}

@get:StringRes
private val Language.title: Int
    get() =
        when (this) {
            Language.System -> R.string.settings_language_system
            Language.English -> R.string.settings_language_english
            Language.German -> R.string.settings_language_german
        }

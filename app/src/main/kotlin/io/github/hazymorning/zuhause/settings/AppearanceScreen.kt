package io.github.hazymorning.zuhause.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.card.percentOf
import io.github.hazymorning.zuhause.design.control.LabelledSlider
import io.github.hazymorning.zuhause.design.control.Tabs
import io.github.hazymorning.zuhause.design.navigation.TitledList
import io.github.hazymorning.zuhause.design.settings.AccentChoice
import io.github.hazymorning.zuhause.design.settings.ListRow
import io.github.hazymorning.zuhause.design.settings.RowMark
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.settings.SettingsSection
import io.github.hazymorning.zuhause.design.theme.Accent
import io.github.hazymorning.zuhause.design.theme.Corners
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.WithCorners

/**
 * How the app looks, on a page of its own from Settings, every choice in sight and applied at once: the theme as three
 * tabs, the accent as a row of swatches with a colour of one's own behind the last, how round the [corners] are as a
 * slider from square to round, and the language as a list, each named in its own language as Android's lists name
 * them, the chosen one with a check. The corners show on this page while the slider moves, and the whole app takes them
 * once the finger lifts. A pull down closes the page ([onClose]).
 */
@Composable
fun AppearanceScreen(
    appearance: Appearance,
    accent: Accent,
    corners: Corners,
    language: Language,
    onAppearance: (Appearance) -> Unit,
    onAccent: (Accent) -> Unit,
    onCorners: (Corners) -> Unit,
    onLanguage: (Language) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null,
) {
    // The corners the slider is on while they are not kept yet; once they are, the kept ones show.
    var moving by remember { mutableStateOf<Corners?>(null) }
    LaunchedEffect(corners) { if (moving == corners) moving = null }
    val shown = moving ?: corners
    WithCorners(shown) {
        AppearanceList(
            appearance = appearance,
            accent = accent,
            corners = shown,
            language = language,
            onAppearance = onAppearance,
            onAccent = onAccent,
            onCorners = { moving = it },
            onCornersKept = { moving?.let(onCorners) },
            onLanguage = onLanguage,
            contentPadding = contentPadding,
            modifier = modifier,
            onClose = onClose,
        )
    }
}

@Composable
private fun AppearanceList(
    appearance: Appearance,
    accent: Accent,
    corners: Corners,
    language: Language,
    onAppearance: (Appearance) -> Unit,
    onAccent: (Accent) -> Unit,
    onCorners: (Corners) -> Unit,
    onCornersKept: () -> Unit,
    onLanguage: (Language) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier,
    onClose: (() -> Unit)?,
) {
    TitledList(
        title = stringResource(R.string.settings_appearance),
        contentPadding = contentPadding,
        modifier = modifier,
        onClose = onClose,
    ) {
        item {
            SettingsSection(title = stringResource(R.string.settings_theme)) {
                Tabs(
                    options = Appearance.entries.map { stringResource(it.title) },
                    selected = appearance.ordinal,
                    onSelect = { onAppearance(Appearance.entries[it]) },
                )
            }
        }
        item {
            SettingsSection(title = stringResource(R.string.settings_accent)) {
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
            SettingsSection(title = stringResource(R.string.settings_corners)) {
                SettingsGroup(
                    rows =
                    listOf {
                        val locale = LocalConfiguration.current.locales[0]
                        LabelledSlider(
                            label = stringResource(R.string.settings_corners_roundness),
                            valueText = Formats.percentage(percentOf(corners.share), locale),
                            value = corners.share,
                            onValueChange = { onCorners(Corners.at(it)) },
                            onValueChangeFinished = onCornersKept,
                            resolution = Corners.STEPS,
                            modifier = Modifier.padding(vertical = Spacing.inset),
                        )
                    },
                )
            }
        }
        item {
            SettingsSection(title = stringResource(R.string.settings_language)) {
                SettingsGroup(
                    rows =
                    Language.entries.map { choice ->
                        @Composable {
                            ListRow(
                                title = stringResource(choice.title),
                                mark = if (choice == language) RowMark.Selected else RowMark.Unselected,
                                onTap = { onLanguage(choice) },
                                isPlain = true,
                            )
                        }
                    },
                )
            }
        }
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

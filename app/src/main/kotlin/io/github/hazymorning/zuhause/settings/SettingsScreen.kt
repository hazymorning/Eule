package io.github.hazymorning.zuhause.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.HeaderList
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.control.DropdownRow
import io.github.hazymorning.zuhause.design.navigation.ScreenHeader
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.navigation.ShownTab
import io.github.hazymorning.zuhause.design.navigation.defaultTabs
import io.github.hazymorning.zuhause.design.navigation.tabName
import io.github.hazymorning.zuhause.design.settings.AccentChoice
import io.github.hazymorning.zuhause.design.settings.ListRow
import io.github.hazymorning.zuhause.design.settings.RowMark
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.settings.SettingsRow
import io.github.hazymorning.zuhause.design.settings.WarningButton
import io.github.hazymorning.zuhause.design.settings.accentName
import io.github.hazymorning.zuhause.design.sheet.Sheet
import io.github.hazymorning.zuhause.design.theme.Accent
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.update.UpdateState

/**
 * The edit part of Settings, on its top: edit mode for the whole app ([onEdit]), the bottom navigation's page with its
 * [tabs] ([onBottomBar]) and the bundles page ([onBundles]) with how many bundles are [suggested] and made ([bundles]).
 */
data class SettingsEdit(
    val tabs: List<ShownTab> = defaultTabs,
    val suggested: Int = 0,
    val bundles: Int = 0,
    val onEdit: () -> Unit = {},
    val onBottomBar: () -> Unit = {},
    val onBundles: () -> Unit = {},
)

/**
 * Settings (light-phone6), full screen under its header, in four calm groups. Edit first: edit mode, the bottom menu
 * and the bundles of speakers, each a row with what it holds now and a chevron. Then the home in one row, its name over
 * its connection and address, with a note while the connection is unencrypted. Then how the app looks: the theme and
 * the language, each a row that opens its choices, and the accent with its swatches, all of which apply at once. Then
 * about the app: its version, the update and the open-source licences ([onLicences]); last, apart, sign-out behind a
 * confirmation.
 */
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    update: UpdateState,
    language: Language,
    appearance: Appearance,
    onBack: () -> Unit,
    onLanguage: (Language) -> Unit,
    onAppearance: (Appearance) -> Unit,
    onAccent: (Accent) -> Unit,
    onLicences: () -> Unit,
    onSignOut: () -> Unit,
    actions: UpdateActions,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    edit: SettingsEdit = SettingsEdit(),
) {
    var isSigningOut by rememberSaveable { mutableStateOf(false) }
    HeaderList(
        header = { ScreenHeader(title = stringResource(R.string.settings_heading), onBack = onBack) },
        contentPadding = contentPadding,
        modifier = modifier.testTag(TestTags.SETTINGS),
    ) {
        item { Group(title = stringResource(R.string.settings_edit), rows = editRows(edit)) }
        item {
            Group(
                title = stringResource(R.string.settings_home),
                rows = listOf { HomeRow(state) },
                note = stringResource(R.string.connect_cleartext).takeIf { state.isCleartext },
            )
        }
        item {
            val rows =
                lookRows(
                    appearance = appearance,
                    language = language,
                    accent = state.accent,
                    onAppearance = onAppearance,
                    onLanguage = onLanguage,
                    onAccent = onAccent,
                )
            Group(title = stringResource(R.string.settings_appearance), rows = rows)
        }
        item {
            val title = stringResource(R.string.settings_about, stringResource(R.string.app_name))
            Group(title = title, rows = aboutRows(update = update, actions = actions, onLicences = onLicences))
        }
        item {
            WarningButton(
                text = stringResource(R.string.sign_out),
                onTap = { isSigningOut = true },
                modifier = Modifier.padding(horizontal = Spacing.page).padding(top = Spacing.xl),
            )
        }
    }
    if (isSigningOut) {
        Sheet(
            title = stringResource(R.string.sign_out_title, state.homeName),
            onDismiss = { isSigningOut = false },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xl)) {
                Text(
                    text = stringResource(R.string.sign_out_body),
                    style = Zuhause.type.body,
                    colour = Zuhause.colours.textSecondary,
                )
                WarningButton(text = stringResource(R.string.sign_out), onTap = onSignOut)
            }
        }
    }
}

// Edit mode, the bottom menu with its tabs by name, and the bundles with how many are suggested, else made.
@Composable
private fun editRows(edit: SettingsEdit): List<@Composable () -> Unit> {
    val tabs = edit.tabs.map { tabName(it) }.joinToString(", ")
    val bundles =
        when {
            edit.suggested > 0 -> pluralStringResource(R.plurals.settings_bundles_suggested, edit.suggested, edit.suggested)
            edit.bundles > 0 -> pluralStringResource(R.plurals.settings_bundles_count, edit.bundles, edit.bundles)
            else -> null
        }
    return listOf(
        {
            ListRow(
                title = stringResource(R.string.settings_edit_start),
                detail = stringResource(R.string.settings_edit_start_detail),
                mark = RowMark.Next,
                onTap = edit.onEdit,
                modifier = Modifier.testTag(TestTags.SETTINGS_EDIT),
            )
        },
        {
            ListRow(
                title = stringResource(R.string.edit_tabs),
                detail = tabs,
                mark = RowMark.Next,
                onTap = edit.onBottomBar,
            )
        },
        {
            ListRow(
                title = stringResource(R.string.bundles_heading),
                detail = bundles,
                mark = RowMark.Next,
                onTap = edit.onBundles,
            )
        },
    )
}

// The home in one row: its name over how it is connected and where its server is.
@Composable
private fun HomeRow(state: SettingsUiState) {
    val connection = stringResource(connectionText(state.connection, state.isAtHome))
    ListRow(
        title = state.homeName,
        detail = listOfNotNull(connection, state.address).joinToString(Formats.SEPARATOR),
    )
}

// A section of rows under its header, and a [note] under the rows.
@Composable
private fun Group(title: String, rows: List<@Composable () -> Unit>, note: String? = null) {
    Column(
        modifier = Modifier.padding(horizontal = Spacing.page),
        verticalArrangement = Arrangement.spacedBy(Spacing.sectionTitle),
    ) {
        SectionHeader(title = title)
        SettingsGroup(rows = rows)
        if (note != null) Note(note)
    }
}

// A quiet line under a group, a little further off than the header above it, clear of the cards' shadow.
@Composable
private fun Note(text: String) {
    Text(
        text = text,
        style = Zuhause.type.label,
        colour = Zuhause.colours.textSecondary,
        modifier = Modifier.padding(top = Spacing.xs + Spacing.xxs),
    )
}

@get:StringRes
private val Language.title: Int
    get() =
        when (this) {
            Language.System -> R.string.settings_language_system
            Language.English -> R.string.settings_language_english
            Language.German -> R.string.settings_language_german
        }

// The theme and the language, each a row that opens its choices, the language each named in its own language as
// Android's lists name them; then the accent, its name over its swatches in the same row, without a line between.
@Composable
private fun lookRows(
    appearance: Appearance,
    language: Language,
    accent: Accent,
    onAppearance: (Appearance) -> Unit,
    onLanguage: (Language) -> Unit,
    onAccent: (Accent) -> Unit,
): List<@Composable () -> Unit> {
    val themes = Appearance.entries.map { stringResource(it.title) }
    val languages = Language.entries.map { stringResource(it.title) }
    return listOf(
        {
            DropdownRow(
                label = stringResource(R.string.settings_theme),
                options = themes,
                selected = appearance.ordinal,
                onSelect = { onAppearance(Appearance.entries[it]) },
            )
        },
        {
            DropdownRow(
                label = stringResource(R.string.settings_language),
                options = languages,
                selected = language.ordinal,
                onSelect = { onLanguage(Language.entries[it]) },
            )
        },
        {
            SettingsRow(label = stringResource(R.string.settings_accent), value = accentName(accent))
            AccentChoice(selected = accent, onSelect = onAccent)
        },
    )
}

@get:StringRes
private val Appearance.title: Int
    get() =
        when (this) {
            Appearance.System -> R.string.settings_appearance_system
            Appearance.Light -> R.string.settings_appearance_light
            Appearance.Dark -> R.string.settings_appearance_dark
        }

@Composable
private fun aboutRows(
    update: UpdateState,
    actions: UpdateActions,
    onLicences: () -> Unit,
): List<@Composable () -> Unit> {
    val appName = stringResource(R.string.app_name)
    val version = stringResource(R.string.settings_version_value, appName, update.version)
    return listOf(
        { SettingsRow(label = stringResource(R.string.settings_version), value = version) },
        { UpdateRow(update.phase, actions) },
        {
            ListRow(
                title = stringResource(R.string.settings_licences),
                mark = RowMark.Next,
                onTap = onLicences,
            )
        },
    )
}

private fun connectionText(connection: SettingsConnection, isAtHome: Boolean): Int =
    when (connection) {
        SettingsConnection.Connected -> {
            if (isAtHome) R.string.settings_connected_home else R.string.settings_connected_away
        }

        SettingsConnection.Starting -> {
            R.string.connection_starting
        }

        SettingsConnection.Reconnecting -> {
            R.string.connection_reconnecting
        }

        SettingsConnection.Unreachable -> {
            R.string.connection_unreachable
        }

        SettingsConnection.Offline -> {
            R.string.connect_no_network
        }
    }

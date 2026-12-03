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
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.HeaderList
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.control.Tabs
import io.github.hazymorning.zuhause.design.control.TextLink
import io.github.hazymorning.zuhause.design.navigation.ScreenHeader
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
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
 * Settings (light-phone6), full screen under its header: the home, its connection and server; the appearance and the
 * accent, which apply at once; the way into edit mode, which arranges the pages and the bottom bar ([onEdit]); the
 * language; about the app: its version, the update and the open-source licences ([onLicences]); sign-out behind a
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
    onEdit: () -> Unit,
    onLicences: () -> Unit,
    onSignOut: () -> Unit,
    actions: UpdateActions,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    var isSigningOut by rememberSaveable { mutableStateOf(false) }
    HeaderList(
        header = { ScreenHeader(title = stringResource(R.string.settings_heading), onBack = onBack) },
        contentPadding = contentPadding,
        modifier = modifier.testTag(TestTags.SETTINGS),
    ) {
        item {
            Group(
                title = stringResource(R.string.settings_connection),
                rows = connectionRows(state),
                note = stringResource(R.string.connect_cleartext).takeIf { state.isCleartext },
            )
        }
        item {
            val rows =
                appearanceRows(
                    appearance = appearance,
                    accent = state.accent,
                    onAppearance = onAppearance,
                    onAccent = onAccent,
                )
            Group(title = stringResource(R.string.settings_appearance), rows = rows)
        }
        item {
            Group(
                title = stringResource(R.string.settings_arrange),
                rows = arrangeRows(onEdit),
                note = stringResource(R.string.settings_arrange_note),
            )
        }
        item { Group(title = stringResource(R.string.settings_language), rows = languageRows(language, onLanguage)) }
        item {
            val title = stringResource(R.string.settings_about, stringResource(R.string.app_name))
            Group(title = title, rows = aboutRows(update = update, actions = actions, onLicences = onLicences))
        }
        item {
            WarningButton(
                text = stringResource(R.string.sign_out),
                onTap = { isSigningOut = true },
                modifier = Modifier.padding(horizontal = Spacing.page),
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
                    colour = Zuhause.colours.inkSecondary,
                )
                WarningButton(text = stringResource(R.string.sign_out), onTap = onSignOut)
            }
        }
    }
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
        colour = Zuhause.colours.inkSecondary,
        modifier = Modifier.padding(top = Spacing.xs + Spacing.xxs),
    )
}

// The way into edit mode, a link at the end of a row as the licences have theirs.
@Composable
private fun arrangeRows(onEdit: () -> Unit): List<@Composable () -> Unit> =
    listOf {
        SettingsRow(label = stringResource(R.string.settings_arrange_pages)) {
            TextLink(text = stringResource(R.string.settings_edit), onTap = onEdit)
        }
    }

@Composable
private fun connectionRows(state: SettingsUiState): List<@Composable () -> Unit> {
    val connection = stringResource(connectionText(state.connection, state.isAtHome))
    return listOfNotNull(
        { SettingsRow(label = stringResource(R.string.settings_home), value = state.homeName) },
        { SettingsRow(label = stringResource(R.string.settings_connection), value = connection) },
        state.address?.let { address ->
            { SettingsRow(label = stringResource(R.string.settings_server), value = address) }
        },
    )
}

// The phone's language, then English and German, each named in its own language as Android's lists name them.
@Composable
private fun languageRows(selected: Language, onSelect: (Language) -> Unit): List<@Composable () -> Unit> =
    Language.entries.map { language ->
        {
            ListRow(
                title = stringResource(language.title),
                mark = if (language == selected) RowMark.Selected else RowMark.Unselected,
                onTap = { onSelect(language) },
            )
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

// The look as the phone has it, always light or always dark, as three tabs; the accent under them in the same row,
// without a line between: both are how the app looks.
@Composable
private fun appearanceRows(
    appearance: Appearance,
    accent: Accent,
    onAppearance: (Appearance) -> Unit,
    onAccent: (Accent) -> Unit,
): List<@Composable () -> Unit> {
    val options = Appearance.entries.map { stringResource(it.title) }
    return listOf {
        Tabs(
            options = options,
            selected = appearance.ordinal,
            onSelect = { onAppearance(Appearance.entries[it]) },
            modifier = Modifier.padding(top = Spacing.l, bottom = Spacing.xs),
        )
        SettingsRow(label = stringResource(R.string.settings_accent), value = accentName(accent))
        AccentChoice(selected = accent, onSelect = onAccent)
    }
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
            SettingsRow(label = stringResource(R.string.settings_licences)) {
                TextLink(text = stringResource(R.string.settings_licences_show), onTap = onLicences)
            }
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

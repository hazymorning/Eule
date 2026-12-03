package io.github.hazymorning.zuhause.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import io.github.hazymorning.zuhause.design.navigation.ShownTab
import io.github.hazymorning.zuhause.design.navigation.Tab
import io.github.hazymorning.zuhause.design.navigation.glyphsFor
import io.github.hazymorning.zuhause.design.navigation.moved
import io.github.hazymorning.zuhause.design.navigation.tabName
import io.github.hazymorning.zuhause.design.navigation.withGlyph
import io.github.hazymorning.zuhause.design.settings.AccentChoice
import io.github.hazymorning.zuhause.design.settings.GlyphChoice
import io.github.hazymorning.zuhause.design.settings.ListRow
import io.github.hazymorning.zuhause.design.settings.RowMark
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.settings.SettingsRow
import io.github.hazymorning.zuhause.design.settings.TabRow
import io.github.hazymorning.zuhause.design.settings.WarningButton
import io.github.hazymorning.zuhause.design.settings.accentName
import io.github.hazymorning.zuhause.design.sheet.Sheet
import io.github.hazymorning.zuhause.design.theme.Accent
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.edit.DragScroll
import io.github.hazymorning.zuhause.edit.EditBar
import io.github.hazymorning.zuhause.edit.GridActions
import io.github.hazymorning.zuhause.edit.GridEdit
import io.github.hazymorning.zuhause.edit.ReorderGrid
import io.github.hazymorning.zuhause.edit.rememberDragScroll
import io.github.hazymorning.zuhause.update.UpdateState

/**
 * Settings (light-phone6), full screen under its header: the home, its connection and server; the appearance and the
 * accent, which apply at once; the bottom navigation's tabs, to move and to give another glyph ([onTabs]); the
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
    onTabs: (List<ShownTab>) -> Unit,
    onLicences: () -> Unit,
    onSignOut: () -> Unit,
    actions: UpdateActions,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    var isSigningOut by rememberSaveable { mutableStateOf(false) }
    var choosing by rememberSaveable { mutableStateOf<Tab?>(null) }
    val scroll = rememberDragScroll(rememberLazyListState())
    HeaderList(
        header = { ScreenHeader(title = stringResource(R.string.settings_heading), onBack = onBack) },
        contentPadding = contentPadding,
        modifier = modifier.testTag(TestTags.SETTINGS),
        scroll = scroll,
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
            TabsGroup(
                tabs = state.tabs,
                scroll = scroll,
                onChoose = { choosing = it },
                onMove = { tab, before, after -> onTabs(state.tabs.moved(tab, before, after)) },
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
    choosing?.let { tab ->
        GlyphSheet(
            tab = tab,
            tabs = state.tabs,
            onTabs = onTabs,
            onDismiss = { choosing = null },
        )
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

// The bottom navigation's tabs as cards in their order, each to move by its grip or a long press, and a tap from the
// choice of its glyph; a note under them says so.
@Composable
private fun TabsGroup(
    tabs: List<ShownTab>,
    scroll: DragScroll,
    onChoose: (Tab) -> Unit,
    onMove: (tab: Tab, before: Tab?, after: Tab?) -> Unit,
) {
    val names = Tab.entries.associateWith { tabName(it) }
    val glyphs = tabs.associate { it.tab to it.glyph }
    val edit =
        GridEdit(
            bar = EditBar(isEditing = true),
            actions = GridActions(onTap = onChoose, onMove = onMove),
            label = names::getValue,
            scroll = scroll,
        )
    Column(
        modifier = Modifier.padding(horizontal = Spacing.page),
        verticalArrangement = Arrangement.spacedBy(Spacing.sectionTitle),
    ) {
        SectionHeader(title = stringResource(R.string.settings_navigation))
        ReorderGrid(
            items = tabs.map { it.tab },
            isWide = { true },
            edit = edit,
            shape = RoundedCornerShape(Radii.card),
        ) { tab ->
            TabRow(glyph = glyphs.getValue(tab), name = names.getValue(tab))
        }
        Note(stringResource(R.string.settings_navigation_note))
    }
}

// The glyphs [tab] can wear, its own and those no other tab wears; one chosen closes the sheet.
@Composable
private fun GlyphSheet(tab: Tab, tabs: List<ShownTab>, onTabs: (List<ShownTab>) -> Unit, onDismiss: () -> Unit) {
    var isOpen by remember(tab) { mutableStateOf(true) }
    val worn = tabs.firstOrNull { it.tab == tab }?.glyph ?: return
    Sheet(
        title = stringResource(R.string.settings_tab_glyph, tabName(tab)),
        onDismiss = onDismiss,
        isOpen = isOpen,
    ) {
        GlyphChoice(
            glyphs = tabs.glyphsFor(tab),
            selected = worn,
            onSelect = { glyph ->
                if (glyph != worn) onTabs(tabs.withGlyph(tab, glyph))
                isOpen = false
            },
        )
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

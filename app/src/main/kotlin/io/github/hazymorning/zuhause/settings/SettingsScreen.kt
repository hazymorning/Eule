package io.github.hazymorning.zuhause.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.HeaderList
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.control.WideButton
import io.github.hazymorning.zuhause.design.navigation.TabHeader
import io.github.hazymorning.zuhause.design.settings.ListRow
import io.github.hazymorning.zuhause.design.settings.RowMark
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.settings.SignOff
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.update.UpdateState
import kotlinx.coroutines.flow.first

/**
 * The edit part of Settings, on its top: edit mode for the whole app ([onEdit]), in which the bottom menu is arranged
 * where it lies, and the bundles page ([onBundles]) with how many bundles are [suggested] and made ([bundles]).
 */
data class SettingsEdit(
    val suggested: Int = 0,
    val bundles: Int = 0,
    val onEdit: () -> Unit = {},
    val onBundles: () -> Unit = {},
)

/** The pages Settings opens: how the app looks, the home and its server, privacy, and the open-source licences. */
data class SettingsPages(
    val onAppearance: () -> Unit = {},
    val onServer: () -> Unit = {},
    val onPrivacy: () -> Unit = {},
    val onLicences: () -> Unit = {},
)

/**
 * Settings (light-phone6), the last tab, short enough to take in at once: every row either opens a page, which its
 * chevron says, or tells one thing. First edit mode, as the one button of the screen, with a line that says what it
 * arranges. Then what the app is set up with: how it looks, with the theme chosen now, and the bundles of speakers,
 * with how many are suggested or made. Then the home, by its name and how it is connected, which opens the page of its
 * server, where signing out is. Last the app itself: its version with what its update does, what it keeps and sends,
 * and the licences. The page ends on the app's mark and name ([SignOff]), which come once it has been scrolled to its
 * end, or at once where it is too short to scroll, and stay while Settings is open.
 */
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    update: UpdateState,
    appearance: Appearance,
    actions: UpdateActions,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    edit: SettingsEdit = SettingsEdit(),
    pages: SettingsPages = SettingsPages(),
) {
    val list = rememberLazyListState()
    var isEndReached by remember { mutableStateOf(false) }
    LaunchedEffect(list) {
        snapshotFlow { list.layoutInfo.totalItemsCount > 0 && !list.canScrollForward }.first { it }
        isEndReached = true
    }
    HeaderList(
        header = { TabHeader(title = stringResource(R.string.settings_heading)) },
        contentPadding = contentPadding,
        modifier = modifier.testTag(TestTags.SETTINGS),
        list = list,
        end = Spacing.signOff,
    ) {
        item { EditStart(onEdit = edit.onEdit) }
        item {
            SettingsSection(title = null) {
                SettingsGroup(rows = setUpRows(appearance = appearance, edit = edit, onAppearance = pages.onAppearance))
            }
        }
        item {
            SettingsSection(title = stringResource(R.string.settings_home)) {
                SettingsGroup(rows = listOf { HomeRow(state, pages.onServer) })
            }
        }
        item {
            SettingsSection(title = stringResource(R.string.settings_about, stringResource(R.string.app_name))) {
                SettingsGroup(rows = aboutRows(update = update, actions = actions, pages = pages))
            }
        }
        item {
            SignOff(
                name = stringResource(R.string.app_name),
                isShown = isEndReached,
                modifier = Modifier.padding(top = Spacing.signOff - Spacing.section),
            )
        }
    }
}

// Edit mode, the screen's one button, and under it what it arranges, in a few words.
@Composable
private fun EditStart(onEdit: () -> Unit) {
    Column(
        modifier = Modifier.padding(horizontal = Spacing.page),
        verticalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        WideButton(
            text = stringResource(R.string.settings_edit),
            onTap = onEdit,
            modifier = Modifier.testTag(TestTags.SETTINGS_EDIT),
        )
        Text(
            text = stringResource(R.string.settings_edit_hint),
            style = Zuhause.type.label,
            colour = Zuhause.colours.textSecondary,
        )
    }
}

// How the app looks, with the theme chosen now, and the bundles of speakers with how many are suggested, else made;
// each opens its page.
@Composable
private fun setUpRows(appearance: Appearance, edit: SettingsEdit, onAppearance: () -> Unit): List<@Composable () -> Unit> {
    val bundles =
        when {
            edit.suggested > 0 -> pluralStringResource(R.plurals.settings_bundles_suggested, edit.suggested, edit.suggested)
            edit.bundles > 0 -> pluralStringResource(R.plurals.settings_bundles_count, edit.bundles, edit.bundles)
            else -> null
        }
    return listOf(
        {
            ListRow(
                title = stringResource(R.string.settings_appearance),
                detail = stringResource(appearance.title),
                mark = RowMark.Next,
                onTap = onAppearance,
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

// The home in one row, its name over how it is connected; it opens the page of its server.
@Composable
private fun HomeRow(state: SettingsUiState, onServer: () -> Unit) {
    ListRow(
        title = state.homeName,
        detail = stringResource(connectionText(state.connection, state.isAtHome)),
        mark = RowMark.Next,
        onTap = onServer,
    )
}

/** The theme's name, as Settings and its page of the app's look say it. */
@get:StringRes
internal val Appearance.title: Int
    get() =
        when (this) {
            Appearance.System -> R.string.settings_appearance_system
            Appearance.Light -> R.string.settings_appearance_light
            Appearance.Dark -> R.string.settings_appearance_dark
        }

// The app's version with what its update does, in one row, then privacy and the licences, which open their pages.
@Composable
private fun aboutRows(
    update: UpdateState,
    actions: UpdateActions,
    pages: SettingsPages,
): List<@Composable () -> Unit> =
    listOf(
        { UpdateRow(update, actions) },
        {
            ListRow(
                title = stringResource(R.string.settings_privacy),
                mark = RowMark.Next,
                onTap = pages.onPrivacy,
            )
        },
        {
            ListRow(
                title = stringResource(R.string.settings_licences),
                mark = RowMark.Next,
                onTap = pages.onLicences,
            )
        },
    )

/** How the home is connected, in a few words. */
@StringRes
internal fun connectionText(connection: SettingsConnection, isAtHome: Boolean): Int =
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

package io.github.hazymorning.zuhause.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.control.WideButton
import io.github.hazymorning.zuhause.design.navigation.TitledList
import io.github.hazymorning.zuhause.design.settings.ListRow
import io.github.hazymorning.zuhause.design.settings.RowMark
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.settings.SettingsSection
import io.github.hazymorning.zuhause.design.settings.SignOff
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.feature.R as FeatureR
import io.github.hazymorning.zuhause.update.UpdateState

/** The pages Settings opens: how the app looks, the home and its server, privacy, and the open-source licences. */
data class SettingsPages(
    val onAppearance: () -> Unit = {},
    val onServer: () -> Unit = {},
    val onPrivacy: () -> Unit = {},
    val onLicences: () -> Unit = {},
)

/**
 * Settings (light-phone6), the last tab, short enough to take in at once: every row either opens a page, which its
 * chevron says, or tells one thing. First edit mode for the whole app ([onEdit]), in which the bottom menu is arranged
 * where it lies, as the one button of the screen, with a line that says what it arranges. Then what the app is set up
 * with: how it looks, with the theme chosen now, and the rows of the blocks that set it up ([setUp]), such as the
 * bundles of speakers. Then the home, by its name and how it is connected, which opens the page of its server, where
 * signing out is. Last the app itself: its version with what its update does, what it keeps and sends, and the
 * licences. The page ends on the app's mark and name ([SignOff]), which come once half of them is in sight, and come
 * anew each time the page is scrolled down to them again after they went out of sight.
 */
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    update: UpdateState,
    appearance: Appearance,
    actions: UpdateActions,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    onEdit: () -> Unit = {},
    setUp: List<@Composable () -> Unit> = emptyList(),
    pages: SettingsPages = SettingsPages(),
) {
    val list = rememberLazyListState()
    val isSignOffShown by rememberIsShown(list, key = SIGN_OFF)
    TitledList(
        title = stringResource(R.string.settings_heading),
        contentPadding = contentPadding,
        modifier = modifier.testTag(TestTags.SETTINGS),
        list = list,
        end = Spacing.section,
    ) {
        item { EditStart(onEdit = onEdit) }
        item {
            SettingsSection(title = null) {
                val looks: @Composable () -> Unit = { AppearanceRow(appearance, pages.onAppearance) }
                SettingsGroup(rows = listOf(looks) + setUp)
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
        item(key = SIGN_OFF) {
            SignOff(name = stringResource(R.string.app_name), isShown = isSignOffShown)
        }
    }
}

// Whether the item of [list] with [key] is shown: from when at least half of it is in sight until none of it is, so that
// it never goes while it can be seen, and only comes again once it has been out of sight.
@Composable
private fun rememberIsShown(list: LazyListState, key: Any): State<Boolean> {
    val isShown = remember { mutableStateOf(false) }
    LaunchedEffect(list, key) {
        snapshotFlow { list.layoutInfo.shareInSight(key) }.collect { share ->
            if (share >= SHOWN_SHARE) isShown.value = true else if (share <= 0f) isShown.value = false
        }
    }
    return isShown
}

// How much of the item with [key] is in sight, from none to all of it: what lies between the list's paddings, which
// the bars over it cover.
private fun LazyListLayoutInfo.shareInSight(key: Any): Float {
    val item = visibleItemsInfo.find { it.key == key }
    if (item == null || item.size <= 0) return 0f
    val top = maxOf(item.offset, 0)
    val bottom = minOf(item.offset + item.size, viewportEndOffset - afterContentPadding)
    return ((bottom - top).toFloat() / item.size).coerceIn(0f, 1f)
}

// The key of the page's last item, the app's mark and name, and how much of it must be in sight for it to come.
private const val SIGN_OFF = "sign_off"
private const val SHOWN_SHARE = 0.5f

// Edit mode, the screen's one button, and under it what it arranges, in a few words.
@Composable
private fun EditStart(onEdit: () -> Unit) {
    Column(
        modifier = Modifier.padding(horizontal = Spacing.page),
        verticalArrangement = Arrangement.spacedBy(Spacing.related),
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

// How the app looks, with the theme chosen now; it opens its page.
@Composable
private fun AppearanceRow(appearance: Appearance, onAppearance: () -> Unit) {
    ListRow(
        title = stringResource(R.string.settings_appearance),
        detail = stringResource(appearance.title),
        mark = RowMark.Next,
        onTap = onAppearance,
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
            FeatureR.string.connection_unreachable
        }

        SettingsConnection.Offline -> {
            R.string.connect_no_network
        }
    }

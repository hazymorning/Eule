package io.github.hazymorning.zuhause.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.BottomBarKey
import io.github.hazymorning.zuhause.HeaderList
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.collectUiState
import io.github.hazymorning.zuhause.design.control.TextLink
import io.github.hazymorning.zuhause.design.navigation.MOST_TABS
import io.github.hazymorning.zuhause.design.navigation.ScreenHeader
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.navigation.ShownTab
import io.github.hazymorning.zuhause.design.navigation.Tab
import io.github.hazymorning.zuhause.design.navigation.added
import io.github.hazymorning.zuhause.design.navigation.moved
import io.github.hazymorning.zuhause.design.navigation.tabName
import io.github.hazymorning.zuhause.design.settings.ListRow
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.settings.TabRow
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.home.shownRooms
import io.github.hazymorning.zuhause.setTabs
import io.github.hazymorning.zuhause.sheet.LocalSheets
import io.github.hazymorning.zuhause.sheet.SheetKey
import io.github.hazymorning.zuhause.tabs

/**
 * The bottom navigation on its page, from Settings' edit part: its tabs, each a row with its glyph and name, which a
 * long press or its grip moves and a tap opens, to choose its glyph or take it out; then the places it can lead to
 * besides, the favourites, a tab taken out and every room, each added at its end with a tap while it has room.
 */
@Composable
fun BottomBarEntry(app: App, backStack: NavBackStack<NavKey>) {
    val tabs by app.state.collectUiState { it.tabs }
    val rooms by app.state.collectUiState { state ->
        state.layout?.shownRooms().orEmpty().mapNotNull { room -> room.name?.let { room.id.value to it } }
    }
    val sheets = LocalSheets.current
    BottomBarScreen(
        tabs = tabs,
        places = placesToAdd(tabs, rooms),
        onBack = { backStack.remove(BottomBarKey) },
        onTap = { sheets.open(SheetKey.EditTab(it)) },
        onMove = { key, before, after -> app.setTabs(tabs.moved(key, before, after)) },
        onAdd = { app.setTabs(tabs.added(it)) },
        contentPadding = WindowInsets.navigationBars.asPaddingValues(),
    )
}

/** The places the bottom navigation does not lead to yet: the favourites and the tabs taken out, then [rooms]. */
internal fun placesToAdd(tabs: List<ShownTab>, rooms: List<Pair<String, String>>): List<ShownTab> {
    val keys = tabs.map { it.key }.toSet()
    val pages = Tab.entries.filter { it != Tab.Room }.map(::ShownTab)
    val roomTabs = rooms.map { (id, name) -> ShownTab(tab = Tab.Room, room = id, name = name) }
    return (pages + roomTabs).filter { it.key !in keys }
}

@Composable
internal fun BottomBarScreen(
    tabs: List<ShownTab>,
    places: List<ShownTab>,
    onBack: () -> Unit,
    onTap: (String) -> Unit,
    onMove: (String, String?, String?) -> Unit,
    onAdd: (ShownTab) -> Unit,
    contentPadding: PaddingValues,
) {
    val scroll = rememberDragScroll(rememberLazyListState())
    val page = Modifier.padding(horizontal = Spacing.page)
    val names = tabs.associate { it.key to tabName(it) }
    val isFull = tabs.size >= MOST_TABS
    HeaderList(
        header = {
            ScreenHeader(
                title = stringResource(R.string.edit_tabs),
                subtitle = stringResource(R.string.edit_tabs_subtitle, MOST_TABS),
                onBack = onBack,
            )
        },
        contentPadding = contentPadding,
        scroll = scroll,
    ) {
        item(key = SHOWN) {
            Column(modifier = page, verticalArrangement = Arrangement.spacedBy(Spacing.sectionTitle)) {
                SectionHeader(title = stringResource(R.string.edit_tabs_shown))
                ReorderGrid(
                    items = tabs.map { it.key },
                    isWide = { true },
                    edit =
                    GridEdit(
                        bar = EditBar(isEditing = true),
                        actions = GridActions(onTap = onTap, onMove = onMove),
                        label = { names[it].orEmpty() },
                        scroll = scroll,
                    ),
                    shape = RoundedCornerShape(Radii.card),
                ) { key -> tabs.find { it.key == key }?.let { TabRow(glyph = it.glyph, name = tabName(it)) } }
            }
        }
        if (places.isNotEmpty()) {
            item(key = PLACES) {
                Column(modifier = page, verticalArrangement = Arrangement.spacedBy(Spacing.sectionTitle)) {
                    SectionHeader(title = stringResource(R.string.edit_tabs_add))
                    if (isFull) {
                        Text(
                            text = stringResource(R.string.edit_tabs_full, MOST_TABS),
                            style = Zuhause.type.body,
                            colour = Zuhause.colours.textSecondary,
                        )
                    } else {
                        SettingsGroup(
                            rows =
                            places.map { place ->
                                {
                                    ListRow(
                                        title = tabName(place),
                                        detail = stringResource(R.string.edit_tabs_room).takeIf { place.room != null },
                                        onTap = { onAdd(place) },
                                        action = {
                                            TextLink(
                                                text = stringResource(R.string.edit_tabs_add_action),
                                                onTap = { onAdd(place) },
                                            )
                                        },
                                    )
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

private const val SHOWN = "shown"
private const val PLACES = "places"

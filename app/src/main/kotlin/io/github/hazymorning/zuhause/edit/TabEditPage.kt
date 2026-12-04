package io.github.hazymorning.zuhause.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.collectUiState
import io.github.hazymorning.zuhause.design.control.WideButton
import io.github.hazymorning.zuhause.design.navigation.ShownTab
import io.github.hazymorning.zuhause.design.navigation.Tab
import io.github.hazymorning.zuhause.design.navigation.added
import io.github.hazymorning.zuhause.design.navigation.choosablePlaces
import io.github.hazymorning.zuhause.design.navigation.glyphsFor
import io.github.hazymorning.zuhause.design.navigation.removed
import io.github.hazymorning.zuhause.design.navigation.tabName
import io.github.hazymorning.zuhause.design.navigation.withGlyph
import io.github.hazymorning.zuhause.design.settings.GlyphChoice
import io.github.hazymorning.zuhause.design.settings.ListRow
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.home.shownRooms
import io.github.hazymorning.zuhause.setTabs
import io.github.hazymorning.zuhause.sheet.SheetKey
import io.github.hazymorning.zuhause.tabs

/**
 * A tab of the bottom navigation on its page, which a tap on it opens in edit mode: first the way to its place
 * ([onOpen]), as the tap that led there now leads here; then the glyphs it can wear, its own and those no other tab
 * wears; and, for any tab but Home, taking it out of the menu. Each applies at once and ends with [onDone]. Null for
 * a tab the menu does not have.
 */
@Composable
internal fun tabEditPage(app: App, key: SheetKey.EditTab, onOpen: (ShownTab) -> Unit, onDone: () -> Unit): EditPage? {
    val tabs by app.state.collectUiState { it.tabs }
    val tab = tabs.firstOrNull { it.key == key.tab } ?: return null
    return EditPage(title = tabName(tab), subtitle = stringResource(R.string.edit_tabs)) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xl)) {
            WideButton(
                text = stringResource(R.string.edit_tab_open),
                onTap = {
                    onOpen(tab)
                    onDone()
                },
            )
            Field(stringResource(R.string.edit_tab_glyph)) {
                GlyphChoice(
                    glyphs = tabs.glyphsFor(tab.key),
                    selected = tab.glyph,
                    onSelect = { glyph ->
                        if (glyph != tab.glyph) app.setTabs(tabs.withGlyph(tab.key, glyph))
                        onDone()
                    },
                )
            }
            if (tab.tab != Tab.Home) {
                WideButton(
                    text = stringResource(R.string.edit_tab_remove),
                    onTap = {
                        app.setTabs(tabs.removed(tab.key))
                        onDone()
                    },
                    isQuiet = true,
                )
            }
        }
    }
}

/**
 * The places the bottom navigation does not lead to yet, which the plus at its end opens in edit mode: the favourites,
 * search and any tab taken out, then every room; a tap adds one at the end of the tabs and ends with [onDone].
 */
@Composable
internal fun addTabPage(app: App, onDone: () -> Unit): EditPage {
    val tabs by app.state.collectUiState { it.tabs }
    val rooms by app.state.collectUiState { state ->
        state.layout?.shownRooms().orEmpty().mapNotNull { room -> room.name?.let { room.id.value to it } }
    }
    val room = stringResource(R.string.edit_tabs_room)
    return EditPage(title = stringResource(R.string.edit_tabs_add), subtitle = stringResource(R.string.edit_tabs)) {
        SettingsGroup(
            rows =
            placesToAdd(tabs, rooms).map { place ->
                @Composable {
                    ListRow(
                        title = tabName(place),
                        detail = room.takeIf { place.room != null },
                        onTap = {
                            app.setTabs(tabs.added(place))
                            onDone()
                        },
                    )
                }
            },
        )
    }
}

/** The places the bottom navigation does not lead to yet: the pages without a tab of their own, then [rooms]. */
internal fun placesToAdd(tabs: List<ShownTab>, rooms: List<Pair<String, String>>): List<ShownTab> {
    val keys = tabs.map { it.key }.toSet()
    val pages = choosablePlaces.map(::ShownTab)
    val roomTabs = rooms.map { (id, name) -> ShownTab(tab = Tab.Room, room = id, name = name) }
    return (pages + roomTabs).filter { it.key !in keys }
}

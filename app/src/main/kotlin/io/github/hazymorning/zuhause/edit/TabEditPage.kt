package io.github.hazymorning.zuhause.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.collectUiState
import io.github.hazymorning.zuhause.design.navigation.Tab
import io.github.hazymorning.zuhause.design.navigation.glyphsFor
import io.github.hazymorning.zuhause.design.navigation.tabName
import io.github.hazymorning.zuhause.design.navigation.withGlyph
import io.github.hazymorning.zuhause.design.settings.GlyphChoice
import io.github.hazymorning.zuhause.setTabs
import io.github.hazymorning.zuhause.sheet.SheetKey
import io.github.hazymorning.zuhause.tabs

/**
 * A tab of the bottom bar in edit mode: the glyphs it can wear, its own and those no other tab wears. One chosen
 * applies at once and ends with [onDone]. Null for a tab the bar does not know.
 */
@Composable
internal fun tabEditPage(app: App, key: SheetKey.EditTab, onDone: () -> Unit): EditPage? {
    val tabs by app.state.collectUiState { it.tabs }
    val tab = Tab.entries.find { it.name == key.tab } ?: return null
    val worn = tabs.firstOrNull { it.tab == tab }?.glyph ?: return null
    return EditPage(title = tabName(tab), subtitle = stringResource(R.string.edit_tabs)) {
        Field(stringResource(R.string.edit_tab_glyph)) {
            GlyphChoice(
                glyphs = tabs.glyphsFor(tab),
                selected = worn,
                onSelect = { glyph ->
                    if (glyph != worn) app.setTabs(tabs.withGlyph(tab, glyph))
                    onDone()
                },
            )
        }
    }
}

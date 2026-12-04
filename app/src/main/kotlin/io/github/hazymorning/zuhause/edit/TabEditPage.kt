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
import io.github.hazymorning.zuhause.design.navigation.Tab
import io.github.hazymorning.zuhause.design.navigation.glyphsFor
import io.github.hazymorning.zuhause.design.navigation.removed
import io.github.hazymorning.zuhause.design.navigation.tabName
import io.github.hazymorning.zuhause.design.navigation.withGlyph
import io.github.hazymorning.zuhause.design.settings.GlyphChoice
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.setTabs
import io.github.hazymorning.zuhause.sheet.SheetKey
import io.github.hazymorning.zuhause.tabs

/**
 * A tab of the bottom navigation on its page: the glyphs it can wear, its own and those no other tab wears, and, for
 * any tab but Home, taking it out of the menu. Either applies at once and ends with [onDone]. Null for a tab the menu
 * does not have.
 */
@Composable
internal fun tabEditPage(app: App, key: SheetKey.EditTab, onDone: () -> Unit): EditPage? {
    val tabs by app.state.collectUiState { it.tabs }
    val tab = tabs.firstOrNull { it.key == key.tab } ?: return null
    return EditPage(title = tabName(tab), subtitle = stringResource(R.string.edit_tabs)) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xl)) {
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

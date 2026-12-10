package io.github.hazymorning.zuhause.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.navigation.glyphsFor
import io.github.hazymorning.zuhause.design.navigation.tabName
import io.github.hazymorning.zuhause.design.navigation.withGlyph
import io.github.hazymorning.zuhause.design.settings.GlyphChoice
import io.github.hazymorning.zuhause.feature.collectUiState
import io.github.hazymorning.zuhause.setTabs
import io.github.hazymorning.zuhause.sheet.SheetKey
import io.github.hazymorning.zuhause.tabs

/**
 * The glyphs a tab of the bottom navigation can wear, its own and those no other tab wears, from its row in the list
 * of the menu's places. A choice applies at once and leads back to that list ([onDone]). Null for a tab the menu does
 * not have.
 */
@Composable
internal fun tabGlyphPage(app: App, key: SheetKey.TabGlyph, onDone: () -> Unit): EditPage? {
    val tabs by app.state.collectUiState { it.tabs }
    val tab = tabs.firstOrNull { it.key == key.tab } ?: return null
    return EditPage(title = tabName(tab), subtitle = stringResource(R.string.edit_glyph), glyph = tab.glyph) {
        GlyphChoice(
            glyphs = tabs.glyphsFor(tab.key),
            selected = tab.glyph,
            onSelect = { glyph ->
                if (glyph != tab.glyph) app.setTabs(tabs.withGlyph(tab.key, glyph))
                onDone()
            },
        )
    }
}

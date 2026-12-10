package io.github.hazymorning.zuhause.edit

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.sheet.Sheet
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.feature.Pages
import io.github.hazymorning.zuhause.sheet.AddPlace
import io.github.hazymorning.zuhause.sheet.SheetKey
import io.github.hazymorning.zuhause.sheet.Sheets

/**
 * The sheet of edit mode for [key]: a card's page, a player's, a source's, a section's, a room's on Lights, a room's
 * own, the crop of a room picture, the list behind Add, a tab's glyphs, New room, New section, Reset, or whether to
 * keep what changed as edit mode ends without Done. Going from one page to the next, the sheet stays and the new page
 * fades in; after a page's last step, the sheet leaves as it does on a pull down. A card or room that is gone
 * closes it. What the blocks add to a player's page opens their [pages], such as its bundle's. A page opened from a
 * list leads back to that list, by its last step and by the back gesture.
 */
@Composable
fun EditSheet(app: App, sheets: Sheets, key: SheetKey.Edit, pages: Pages) {
    var isOpen by remember { mutableStateOf(true) }
    val close = { isOpen = false }
    val first = remember { key }
    val list = key.list
    val page =
        when (key) {
            is SheetKey.EditCard -> cardEditPage(app = app, key = key, onDone = close, pages = pages)
            is SheetKey.EditPlayer -> playerEditPage(app = app, key = key, onDone = close, pages = pages)
            is SheetKey.EditSource -> sourceEditPage(app = app, key = key, onDone = close)
            is SheetKey.EditSection -> sectionEditPage(app = app, sheets = sheets, key = key, onDone = close)
            is SheetKey.EditLightsRoom -> lightsRoomEditPage(app = app, key = key, onDone = close)
            is SheetKey.EditRoom -> roomEditPage(app = app, sheets = sheets, key = key)
            is SheetKey.Crop -> cropPage(app = app, key = key, onDone = close)
            is SheetKey.Add -> addPage(app = app, sheets = sheets, key = key)
            is SheetKey.TabGlyph -> tabGlyphPage(app = app, key = key, onDone = { list?.let(sheets::open) })
            SheetKey.NewRoom -> newRoomPage(app, sheets)
            is SheetKey.NewSection -> newSectionPage(app, sheets, key)
            is SheetKey.Reset -> resetPage(app = app, room = key.room, onDone = close)
            is SheetKey.LeaveEdit -> leaveEditPage(app = app, key = key, onDone = close)
        }
    if (page == null) {
        LaunchedEffect(key) { sheets.close() }
        return
    }
    Sheet(
        title = page.title,
        subtitle = page.subtitle,
        glyph = Glyph.Edit,
        foot = page.foot,
        onDismiss = sheets::close,
        isOpen = isOpen,
    ) {
        key(key) {
            if (list != null) BackHandler { sheets.open(list) }
            val appear = remember { Animatable(if (key == first) 1f else 0f) }
            LaunchedEffect(appear) { appear.animateTo(1f, Motion.fade()) }
            Column(Modifier.graphicsLayer { alpha = appear.value }) { page.content(this) }
        }
    }
}

// The page a page was opened from, which its last step and Back lead to again: a list, or the sheet of the section
// whose list it is; null for a page opened from a screen.
private val SheetKey.Edit.list: SheetKey.Edit?
    get() =
        when (this) {
            is SheetKey.TabGlyph -> SheetKey.Add(AddPlace.Menu)
            SheetKey.NewRoom -> SheetKey.Add(AddPlace.Home)
            is SheetKey.NewSection -> SheetKey.Add(room?.let(AddPlace::Room) ?: AddPlace.Home).takeIf { isFromList }
            is SheetKey.Add -> (place as? AddPlace.Of)?.let { SheetKey.EditSection(it.section) }
            else -> null
        }

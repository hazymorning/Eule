package io.github.hazymorning.zuhause.edit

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
import io.github.hazymorning.zuhause.design.navigation.ShownTab
import io.github.hazymorning.zuhause.design.sheet.Sheet
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.sheet.SheetKey
import io.github.hazymorning.zuhause.sheet.Sheets

/**
 * The sheet of edit mode for [key]: a card's page, a player's, a source's, a tab's, the places to add as a tab, a
 * room's, the crop of a room picture, Add card, New room or Reset. Going from one page to the next, the sheet stays and the new page fades in;
 * after a page's last step, the sheet leaves as it does on its close button. A card or room that is gone closes it. A
 * player's bundle opens on a page of its own ([onOpenBundle]), and a tab's page leads to its place ([onOpenTab]).
 */
@Composable
fun EditSheet(
    app: App,
    sheets: Sheets,
    key: SheetKey.Edit,
    onOpenRoom: (RoomId) -> Unit,
    onOpenBundle: (ControlId) -> Unit,
    onOpenTab: (ShownTab) -> Unit,
) {
    var isOpen by remember { mutableStateOf(true) }
    val close = { isOpen = false }
    val first = remember { key }
    val page =
        when (key) {
            is SheetKey.EditCard -> {
                cardEditPage(app = app, key = key, onDone = close, onOpenBundle = onOpenBundle)
            }

            is SheetKey.EditPlayer -> {
                playerEditPage(app = app, key = key, onDone = close, onOpenBundle = onOpenBundle)
            }

            is SheetKey.EditSource -> {
                sourceEditPage(app = app, key = key, onDone = close)
            }

            is SheetKey.EditTab -> {
                tabEditPage(app = app, key = key, onOpen = onOpenTab, onDone = close)
            }

            SheetKey.AddTab -> {
                addTabPage(app = app, onDone = close)
            }

            is SheetKey.EditRoom -> {
                roomEditPage(app = app, sheets = sheets, key = key, onOpenRoom = onOpenRoom, onDone = close)
            }

            is SheetKey.Crop -> {
                cropPage(app = app, key = key, onDone = close)
            }

            is SheetKey.AddCard -> {
                addCardPage(app, key.room)
            }

            SheetKey.NewRoom -> {
                newRoomPage(app, sheets)
            }

            is SheetKey.Reset -> {
                resetPage(app = app, room = key.room, onDone = close)
            }
        }
    if (page == null) {
        LaunchedEffect(key) { sheets.close() }
        return
    }
    Sheet(title = page.title, subtitle = page.subtitle, onDismiss = sheets::close, isOpen = isOpen) {
        key(key) {
            val appear = remember { Animatable(if (key == first) 1f else 0f) }
            LaunchedEffect(appear) { appear.animateTo(1f, Motion.fade()) }
            Column(Modifier.graphicsLayer { alpha = appear.value }) { page.content(this) }
        }
    }
}

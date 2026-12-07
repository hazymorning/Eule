package io.github.hazymorning.zuhause.sheet

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.navigation3.runtime.NavKey
import io.github.hazymorning.zuhause.featureSheetKeys
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

/** The one sheet open over the screens (screens 4); opening another replaces it, it never stacks. */
class Sheets(shown: SheetKey? = null) {
    var shown: SheetKey? by mutableStateOf(shown)
        private set

    fun open(key: SheetKey) {
        shown = key
    }

    fun close() {
        shown = null
    }
}

/** Where cards and the status line open their sheets; outside the app's screens (a render) nothing opens. */
val LocalSheets = staticCompositionLocalOf { Sheets() }

@Composable
fun rememberSheets(): Sheets = rememberSaveable(saver = sheetsSaver) { Sheets() }

private val sheetsSaver =
    Saver<Sheets, String>(
        save = { sheets -> sheets.shown?.let { sheetJson.encodeToString(SheetKey.serializer(), it) } },
        restore = { saved -> Sheets(sheetJson.decodeFromString(SheetKey.serializer(), saved)) },
    )

// A block's sheet is kept by its own key.
private val sheetJson =
    Json { serializersModule = SerializersModule { polymorphic(NavKey::class) { featureSheetKeys() } } }

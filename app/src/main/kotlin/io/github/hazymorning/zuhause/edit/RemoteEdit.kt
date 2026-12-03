package io.github.hazymorning.zuhause.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.sheet.EditPlace
import io.github.hazymorning.zuhause.sheet.SheetKey
import io.github.hazymorning.zuhause.sheet.Sheets

/** The remote in edit mode: a tap opens the sheet of a TV or of one of its sources, hidden ones too. */
data class RemoteEdit(
    val bar: EditBar = EditBar(),
    val onTv: (ControlId) -> Unit = {},
    val onSource: (tv: ControlId, source: String) -> Unit = { _, _ -> },
)

/** The remote's edit mode on the app: a TV's sheet or a source's, each able to hide it on the remote. */
@Composable
fun rememberRemoteEdit(app: App, sheets: Sheets): RemoteEdit {
    val bar = rememberEditBar(app)
    return remember(app, sheets, bar) {
        RemoteEdit(
            bar = bar,
            onTv = { sheets.open(SheetKey.EditPlayer(it, EditPlace.Remote)) },
            onSource = { tv, source -> sheets.open(SheetKey.EditSource(tv, source)) },
        )
    }
}

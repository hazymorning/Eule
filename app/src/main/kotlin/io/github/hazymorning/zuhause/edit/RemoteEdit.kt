package io.github.hazymorning.zuhause.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.sheet.EditPlace
import io.github.hazymorning.zuhause.sheet.SheetKey
import io.github.hazymorning.zuhause.sheet.Sheets

/**
 * The remote in edit mode ([isEditing]): a tap opens the sheet of a TV or of one of its sources, and one set down on
 * the edit bar leaves the remote alone.
 */
data class RemoteEdit(
    val isEditing: Boolean = false,
    val tvs: GridActions<ControlId> = GridActions(),
    val sources: (tv: ControlId) -> GridActions<String> = { GridActions() },
)

/** The remote's edit mode on the app: a TV's sheet or a source's, and taking either off the remote. */
@Composable
fun rememberRemoteEdit(app: App, sheets: Sheets): RemoteEdit {
    val isEditing = LocalEditMode.current.isOn
    return remember(app, sheets, isEditing) {
        RemoteEdit(
            isEditing = isEditing,
            tvs =
            GridActions(
                onTap = { sheets.open(SheetKey.EditPlayer(it, EditPlace.Remote)) },
                onRemove = { app.takeOff(EditPlace.Remote, LayoutKey.Player(it)) },
            ),
            sources = { tv ->
                GridActions(
                    onTap = { sheets.open(SheetKey.EditSource(tv, it)) },
                    onRemove = { app.takeOff(EditPlace.Remote, LayoutKey.Source(tv, it)) },
                )
            },
        )
    }
}

package io.github.hazymorning.zuhause.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.layout.Container
import io.github.hazymorning.zuhause.layout.LayoutKey

/** The remote in edit mode: a TV leaves its picker and a source the TV's grid there, and each comes back. */
data class RemoteEdit(
    val bar: EditBar = EditBar(),
    val onRemoveTv: (ControlId) -> Unit = {},
    val onRestoreTv: (ControlId) -> Unit = {},
    val onRemoveSource: (tv: ControlId, source: String) -> Unit = { _, _ -> },
    val onRestoreSource: (tv: ControlId, source: String) -> Unit = { _, _ -> },
)

/** The remote's edit mode on the app: a badge takes a TV out of the picker, or a source out of a TV's grid. */
@Composable
fun rememberRemoteEdit(app: App): RemoteEdit {
    val bar = rememberEditBar(app)
    return remember(app, bar) {
        RemoteEdit(
            bar = bar,
            onRemoveTv = { app.setShownIn(Container.Remote, LayoutKey.Player(it), isShown = false) },
            onRestoreTv = { app.setShownIn(Container.Remote, LayoutKey.Player(it), isShown = true) },
            onRemoveSource = { tv, source ->
                app.setShownIn(Container.Remote, LayoutKey.Source(tv, source), isShown = false)
            },
            onRestoreSource = { tv, source ->
                app.setShownIn(Container.Remote, LayoutKey.Source(tv, source), isShown = true)
            },
        )
    }
}

package io.github.hazymorning.zuhause.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.collectUiState
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.layout.Container
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.media.players
import io.github.hazymorning.zuhause.sheet.EditPlace
import io.github.hazymorning.zuhause.sheet.SheetKey

/**
 * A speaker without a card of its own on Music, or a TV on the remote, in edit mode: under its name and room as its
 * card shows them, the players it shows as one with, and whether it shows there, which ends with [onDone]. Null once
 * it is gone.
 */
@Composable
internal fun playerEditPage(
    app: App,
    key: SheetKey.EditPlayer,
    onDone: () -> Unit,
    onOpenBundle: (ControlId) -> Unit,
): EditPage? {
    val subject = LayoutKey.Player(key.control)
    val view = if (key.place == EditPlace.Remote) Container.Remote else Container.Music
    val player by app.state.collectUiState { state -> players(state).find { it.id == key.control } }
    val isShown by app.state.collectUiState { state ->
        state.layout?.run { subject !in (if (view == Container.Remote) remote else music).hidden } ?: true
    }
    val shown = player ?: return null
    return EditPage(title = shown.name, subtitle = shown.room) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xl)) {
            BundleLink(app = app, main = shown.id, onOpen = onOpenBundle)
            ShownButton(
                place = key.place,
                isShown = isShown,
                onChange = { app.setShownIn(view, subject, it) },
                onDone = onDone,
            )
        }
    }
}

/** A source of a TV on the remote in edit mode: whether it shows there, which ends with [onDone]. */
@Composable
internal fun sourceEditPage(app: App, key: SheetKey.EditSource, onDone: () -> Unit): EditPage {
    val subject = LayoutKey.Source(key.tv, key.source)
    val tv by app.state.collectUiState { state -> players(state).find { it.id == key.tv }?.name }
    val isShown by app.state.collectUiState { state -> state.layout?.run { subject !in remote.hidden } ?: true }
    return EditPage(title = key.source, subtitle = tv) {
        ShownButton(
            place = EditPlace.Remote,
            isShown = isShown,
            onChange = { app.setShownIn(Container.Remote, subject, it) },
            onDone = onDone,
        )
    }
}

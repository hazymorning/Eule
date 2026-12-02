package io.github.hazymorning.zuhause.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.Container
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.sheet.SheetKey
import io.github.hazymorning.zuhause.sheet.Sheets

/** Favourites in edit mode: the favourites move and leave, the removed ones come back, Add card opens its sheet. */
data class FavouritesEdit(
    val bar: EditBar = EditBar(),
    val favourites: GridActions<CardKey> = GridActions(),
    val onRestore: (CardKey) -> Unit = {},
    val onAddCard: () -> Unit = {},
)

/** Favourites' edit mode on the app, as Home's favourites: a badge takes a card out of the favourites alone. */
@Composable
fun rememberFavouritesEdit(app: App, sheets: Sheets): FavouritesEdit {
    val bar = rememberEditBar(app)
    return remember(app, sheets, bar) {
        FavouritesEdit(
            bar = bar,
            favourites =
            GridActions(
                onTap = { sheets.open(SheetKey.EditCard(it, isFavourite = true)) },
                onMove = { card, before, _ ->
                    app.move(LayoutKey.Card(card), Container.Favourites, before?.let(LayoutKey::Card))
                },
                onRemove = { app.setFavourite(it, isFavourite = false) },
            ),
            onRestore = { app.setFavourite(it, isFavourite = true) },
            onAddCard = { sheets.open(SheetKey.AddCard(room = null)) },
        )
    }
}

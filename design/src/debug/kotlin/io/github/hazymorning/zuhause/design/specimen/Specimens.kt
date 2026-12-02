package io.github.hazymorning.zuhause.design.specimen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import io.github.hazymorning.zuhause.design.card.CardGrid
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.ZuhauseTheme

/**
 * The kit's render specimens, one page per state, written in German like the owner's reference so
 * the two can be laid side by side (render with `-Prender.locale=de`). [photo] is a room picture
 * for the room cards, or a drawn stand-in.
 */
public val kitSpecimens: Map<String, @Composable (photo: ImageBitmap?) -> Unit> =
    mapOf(
        "cards" to { photo -> Page { CardsPage(photo) } },
        "home" to { photo -> Page { HomePage(photo) } },
        "room" to { photo -> Page { RoomPage(photo) } },
        "remote" to { _ -> Page { RemotePage() } },
        "music" to { _ -> Page { MusicPage() } },
        "lights" to { _ -> Page { LightsPage() } },
        "settings" to { _ -> Page { SettingsPage() } },
        "sheets" to { _ -> Page { SheetsPage() } },
        "controls" to { photo -> Page { ControlsPage(photo) } },
    )

@Composable
private fun Page(content: @Composable ColumnScope.() -> Unit) {
    ZuhauseTheme {
        Column(modifier = Modifier.fillMaxWidth().background(Zuhause.colours.canvas), content = content)
    }
}

/** A block of the page with the screen margins. */
@Composable
internal fun Body(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.page, vertical = Spacing.section),
        verticalArrangement = Arrangement.spacedBy(Spacing.section),
        content = content,
    )
}

/** A section: its header and its cards. */
@Composable
internal fun Section(content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sectionHeader), content = content)
}

/** Cards in the kit's grid, as screens lay them out. */
@Composable
internal fun Grid(vararg cards: @Composable (Modifier) -> Unit) {
    CardGrid(count = cards.size) { index, modifier -> cards[index](modifier) }
}

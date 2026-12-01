package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.palette.Accent
import io.github.hazymorning.zuhause.design.palette.Backdrop
import io.github.hazymorning.zuhause.design.palette.Seed

/**
 * This entry with its states named in [lit] shown again once per accent, as the state
 * `accent<Accent>` (components 9: the lit states once per accent, on `generatedHome`).
 */
internal fun CatalogEntry.withAccents(vararg lit: String): CatalogEntry {
    val shown = lit.map { states.getValue(it) }
    val accents =
        Accent.entries.map { accent ->
            "accent$accent" to @Composable { InAccent(accent) { shown.forEach { it() } } }
        }
    return copy(states = states + accents)
}

/** [content] in [accent], in the page's own backdrop: a state that names an accent is drawn in it. */
@Composable
internal fun InAccent(accent: Accent, content: @Composable () -> Unit) {
    val backdrop = LocalPageBackdrop.current.prepared?.backdrop ?: Backdrop.Generated(Seed.Home)
    AppTheme(backdrop = backdrop, accent = accent) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s4)) {
            Note("accent · $accent")
            content()
        }
    }
}

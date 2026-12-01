package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles
import io.github.hazymorning.zuhause.design.component.CardSize
import io.github.hazymorning.zuhause.design.component.LocalShowsTouchTargets
import io.github.hazymorning.zuhause.design.palette.Accent
import io.github.hazymorning.zuhause.design.palette.Backdrop
import io.github.hazymorning.zuhause.design.palette.Seed

/**
 * A card's catalog entry: pages per allowed size, together showing every state with its touch
 * targets outlined. Small cards stand in pairs, as in a grid, until the grid has one column. The
 * specimens named in [lit] are shown again once per accent, every size on one page (components 9).
 */
internal fun cardEntry(
    name: String,
    sizes: List<CardSize>,
    specimens: List<CardSpecimen>,
    lit: List<String> = emptyList(),
): CatalogEntry {
    val pages = specimens.chunked(PAGE)
    val states =
        sizes.flatMap { size ->
            pages.mapIndexed { index, page ->
                "${size.name.lowercase()}${index + 1}" to @Composable {
                    CardStates(
                        size,
                        page,
                    )
                }
            }
        }
    val litSpecimens = specimens.filter { it.label in lit }
    val accents =
        if (litSpecimens.isEmpty()) {
            emptyList()
        } else {
            Accent.entries.map { accent ->
                "accent$accent" to @Composable { AccentStates(accent, sizes, litSpecimens) }
            }
        }
    return CatalogEntry(name = name, states = (states + accents).toMap())
}

// The lit states in [accent], in the page's own backdrop.
@Composable
private fun AccentStates(accent: Accent, sizes: List<CardSize>, specimens: List<CardSpecimen>) {
    val backdrop = LocalPageBackdrop.current.prepared?.backdrop ?: Backdrop.Generated(Seed.Home)
    AppTheme(backdrop = backdrop, accent = accent) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s4)) {
            Note("accent · $accent")
            sizes.forEach { size -> CardStates(size, specimens) }
        }
    }
}

// States per page, so that a page of large cards at font scale 2 fits the render.
private const val PAGE = 12

@Composable
private fun CardStates(size: CardSize, specimens: List<CardSpecimen>) {
    val columns = if (size == CardSize.Small && TextStyles.fontScale < TextStyles.scaleOneColumn) 2 else 1
    CompositionLocalProvider(LocalShowsTouchTargets provides true) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.cardGap)) {
            specimens.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.cardGap)) {
                    row.forEach { specimen ->
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.s1)) {
                            Note(specimen.label, maxLines = 1)
                            specimen.card(size)
                        }
                    }
                    if (row.size < columns) Column(Modifier.weight(1f)) {}
                }
            }
        }
    }
}

/**
 * An interaction source held pressed, for the pressed state: pressed after the first frame, once
 * the scale and the pressed surface both follow it, so the render shows the press settled.
 */
@Composable
internal fun rememberPressed(): MutableInteractionSource {
    val source = remember { MutableInteractionSource() }
    LaunchedEffect(source) {
        withFrameNanos {}
        source.emit(PressInteraction.Press(Offset.Zero))
    }
    return source
}

internal const val LONG_NAME_GERMAN = "Deckenleuchte Kinderzimmer mit Sternhimmel"
internal const val LONG_NAME_ENGLISH = "Living Room Floor Lamp by the Bookshelf X"
internal const val ROOM = "Living Room"

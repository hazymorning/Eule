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
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles
import io.github.hazymorning.zuhause.design.component.CardSize
import io.github.hazymorning.zuhause.design.component.LocalShowsTouchTargets

/**
 * A card's catalog entry: pages per allowed size, together showing every state with its touch
 * targets outlined. Small cards stand in pairs, as in a grid, until the grid has one column.
 */
internal fun cardEntry(name: String, sizes: List<CardSize>, specimens: List<CardSpecimen>): CatalogEntry {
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
    return CatalogEntry(name = name, states = states.toMap())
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

/** An interaction source held pressed, for the pressed state. */
@Composable
internal fun rememberPressed(): MutableInteractionSource {
    val source = remember { MutableInteractionSource() }
    LaunchedEffect(source) { source.emit(PressInteraction.Press(Offset.Zero)) }
    return source
}

internal const val LONG_NAME_GERMAN = "Deckenleuchte Kinderzimmer mit Sternhimmel"
internal const val LONG_NAME_ENGLISH = "Living Room Floor Lamp by the Bookshelf X"
internal const val ROOM = "Living Room"

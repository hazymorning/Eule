package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.design.component.CardSize

/** One state of a card, drawn at the size of the page it is on. */
internal data class CardSpecimen(val label: String, val card: @Composable (CardSize) -> Unit)

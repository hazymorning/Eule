package io.github.hazymorning.zuhause.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.design.component.CardSize as DesignCardSize

/** Whether card grids have one column at this font scale (screens 0.4). */
val isOneColumn: Boolean
    @Composable get() = TextStyles.fontScale >= TextStyles.scaleOneColumn

/**
 * The rows of a card grid (screens 0.4): two Small cards pair up, a Wide or Large card takes a row, and a Small card
 * before a Wide one leaves its half empty. Nothing packs densely, so nothing moves when a card elsewhere changes.
 */
fun List<CardUiState>.rows(isOneColumn: Boolean): List<List<CardUiState>> {
    val rows = mutableListOf<List<CardUiState>>()
    forEach { card ->
        val last = rows.lastOrNull()
        val alone = last?.singleOrNull()?.takeIf { !isOneColumn && it.size == DesignCardSize.Small }
        if (alone != null && card.size == DesignCardSize.Small) {
            rows[rows.lastIndex] = listOf(alone, card)
        } else {
            rows += listOf(card)
        }
    }
    return rows
}

/** One row of a card grid; a Small card alone keeps half the width. */
@Composable
fun CardRow(
    row: List<CardUiState>,
    isDisabled: Boolean,
    onSend: (CardUiState, Command, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isHalf = !isOneColumn && row.singleOrNull()?.size == DesignCardSize.Small
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.cardGap)) {
        row.forEach { card ->
            Box(Modifier.weight(1f)) {
                Card(card = card, isDisabled = isDisabled, onSend = { command, isUse -> onSend(card, command, isUse) })
            }
        }
        if (isHalf) Spacer(Modifier.weight(1f))
    }
}

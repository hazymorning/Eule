package io.github.hazymorning.zuhause.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.design.card.CardGrid
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.haclient.CardType

/** [cards] two to a row, then the speakers and TVs, whose card takes the full width. */
@Composable
fun DeviceCards(
    cards: List<CardUiState>,
    onSend: SendCommand,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false,
) {
    val (players, devices) = cards.partition { it.type == CardType.Media }
    val card = @Composable { shown: CardUiState, cardModifier: Modifier ->
        Card(
            card = shown,
            onSend = { command, isUse -> onSend(command, shown.subjects, isUse) },
            modifier = cardModifier,
            isCompact = isCompact,
        )
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.grid)) {
        if (devices.isNotEmpty()) {
            CardGrid(count = devices.size) { index, cardModifier -> card(devices[index], cardModifier) }
        }
        players.forEach { player -> card(player, Modifier) }
    }
}

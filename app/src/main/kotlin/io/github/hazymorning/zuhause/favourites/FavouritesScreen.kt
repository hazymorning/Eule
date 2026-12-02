package io.github.hazymorning.zuhause.favourites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.HeaderList
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.Card
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.design.card.CardGrid
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.navigation.ScreenHeader
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.state.MessageState
import io.github.hazymorning.zuhause.design.theme.Spacing

/** Favourites: the favourite devices at hand, then the scenes and scripts. */
@Composable
fun FavouritesScreen(
    state: FavouritesUiState,
    onBack: () -> Unit,
    onSend: SendCommand,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    HeaderList(
        header = { ScreenHeader(title = stringResource(R.string.home_favourites), onBack = onBack) },
        contentPadding = contentPadding,
        modifier = modifier,
    ) {
        if (state.favourites.isEmpty() && state.scenes.isEmpty()) {
            item {
                MessageState(
                    glyph = Glyph.Star,
                    title = stringResource(R.string.favourites_empty_title),
                    message = stringResource(R.string.favourites_empty_message),
                )
            }
        }
        if (state.favourites.isNotEmpty()) item(key = FAVOURITES) { Cards(title = null, state.favourites, onSend) }
        if (state.scenes.isNotEmpty()) {
            item(key = SCENES) { Cards(stringResource(R.string.room_section_scenes), state.scenes, onSend) }
        }
    }
}

@Composable
private fun Cards(title: String?, cards: List<CardUiState>, onSend: SendCommand) {
    Column(
        modifier = Modifier.padding(horizontal = Spacing.page),
        verticalArrangement = Arrangement.spacedBy(Spacing.sectionHeader),
    ) {
        if (title != null) SectionHeader(title = title)
        CardGrid(count = cards.size) { index, modifier ->
            val card = cards[index]
            Card(card = card, onSend = { command, isUse -> onSend(command, card.subjects, isUse) }, modifier = modifier)
        }
    }
}

private const val FAVOURITES = "favourites"
private const val SCENES = "scenes"

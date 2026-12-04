package io.github.hazymorning.zuhause.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.card.Card
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.collectUiState
import io.github.hazymorning.zuhause.design.card.CardGrid
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.sheet.Sheet
import io.github.hazymorning.zuhause.design.state.MessageState
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.endingOnWords
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.home.StatusKind

/** The house status overview, from the briefing: what needs a look, each card ready to act on, and the weather. */
@Composable
fun StatusSheet(app: App, onDismiss: () -> Unit) {
    val state by app.state.collectUiState(::statusSheetUiState)
    val shown = state
    if (shown == null) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }
    Sheet(title = stringResource(R.string.status_title), subtitle = shown.homeName, onDismiss = onDismiss) {
        StatusContent(shown) { card, command, isUse -> app.send(command, card.subjects, isUse) }
    }
}

/** The weather outside, from the weather card on Home, while the home has one: now, the hours and the days ahead. */
@Composable
fun WeatherSheet(app: App, onDismiss: () -> Unit) {
    val state by app.state.collectUiState(::statusSheetUiState)
    val shown = state
    val weather = shown?.weather
    if (shown == null || weather == null) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }
    Sheet(title = stringResource(R.string.weather_title), subtitle = shown.homeName, onDismiss = onDismiss) {
        WeatherContent(weather = weather, isUnavailable = shown.isWeatherUnavailable)
    }
}

/**
 * The sections of [state], or a calm word when nothing needs a look; then the weather outside, after the house as on
 * Home, where the home has one. Where words end it, it ends on their baseline.
 */
@Composable
fun StatusContent(state: StatusSheetUiState, onSend: (CardUiState, Command, Boolean) -> Unit) {
    Column(modifier = Modifier.endingOnWords(), verticalArrangement = Arrangement.spacedBy(Spacing.section)) {
        if (state.sections.isEmpty()) {
            MessageState(
                glyph = Glyph.Check,
                title = stringResource(R.string.card_all_clear),
                message = stringResource(R.string.status_calm_message),
            )
        }
        state.sections.forEach { (kind, cards) ->
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sectionTitle)) {
                SectionHeader(title = stringResource(kindText(kind)))
                CardGrid(count = cards.size) { index, modifier ->
                    val card = cards[index]
                    Card(card = card, onSend = { command, isUse -> onSend(card, command, isUse) }, modifier = modifier)
                }
            }
        }
        val weather = state.weather
        if (weather != null) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sectionTitle)) {
                SectionHeader(title = stringResource(R.string.weather_title))
                WeatherContent(weather = weather, isUnavailable = state.isWeatherUnavailable)
            }
        }
    }
}

private fun kindText(kind: StatusKind): Int =
    when (kind) {
        StatusKind.Water -> R.string.status_water
        StatusKind.Smoke -> R.string.status_smoke
        StatusKind.Gas -> R.string.status_gas
        StatusKind.Jammed -> R.string.card_jammed
        StatusKind.Unlocked -> R.string.card_unlocked
        StatusKind.Open -> R.string.card_open
        StatusKind.LightsOn -> R.string.status_lights_on
    }

package io.github.hazymorning.zuhause.render

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.ConnectionNotice
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.navigation.Tab
import io.github.hazymorning.zuhause.design.navigation.defaultTabs
import io.github.hazymorning.zuhause.design.navigation.glyphsFor
import io.github.hazymorning.zuhause.design.navigation.tabName
import io.github.hazymorning.zuhause.design.settings.GlyphChoice
import io.github.hazymorning.zuhause.design.sheet.SheetFrame
import io.github.hazymorning.zuhause.design.sheet.SheetShape
import io.github.hazymorning.zuhause.design.sheet.sheetSide
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.ZuhauseTheme
import io.github.hazymorning.zuhause.edit.Field
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.VacuumAction
import io.github.hazymorning.zuhause.haclient.VacuumPhase
import io.github.hazymorning.zuhause.sheet.ConnectionMessage
import io.github.hazymorning.zuhause.sheet.DetailsSheet
import io.github.hazymorning.zuhause.sheet.DetailsSheetUiState
import io.github.hazymorning.zuhause.sheet.StatusContent
import io.github.hazymorning.zuhause.sheet.WeatherContent
import io.github.hazymorning.zuhause.sheet.connectionTexts
import io.github.hazymorning.zuhause.sheet.detailsSheetUiState
import io.github.hazymorning.zuhause.sheet.statusSheetUiState
import io.github.hazymorning.zuhause.sheet.subtitle
import java.time.LocalTime

// The sheets on the live home, each whole in its frame on the dimmed canvas, however tall: in the app a taller one
// scrolls under its head. A device sheet is the first of its type, the light the one that takes the most and
// "lightOff" one that is off; with nothing unavailable, "offline" shows the first device as if it were; "glyphs" is
// the sheet of Music's tab in edit mode.
val sheetSpecimens: List<Specimen> =
    listOf(
        Specimen(
            name = "sheet",
            states =
            mapOf(
                "light" to { home: Home? -> Device(appState(checkNotNull(home))) { it.richestLight() } },
                "lightOff" to { home: Home? -> Device(appState(checkNotNull(home))) { it.lightOff() } },
                "switch" to { home: Home? -> Device(appState(checkNotNull(home))) { it.firstOf(CardType.Switch) } },
                "climate" to { home: Home? -> Device(appState(checkNotNull(home))) { it.firstOf(CardType.Climate) } },
                "cover" to { home: Home? -> Device(appState(checkNotNull(home))) { it.firstOf(CardType.Cover) } },
                "lock" to { home: Home? -> Device(appState(checkNotNull(home))) { it.firstOf(CardType.Lock) } },
                "camera" to { home: Home? -> Device(appState(checkNotNull(home))) { it.firstOf(CardType.Camera) } },
                "sensor" to { home: Home? -> Device(appState(checkNotNull(home))) { it.firstOf(CardType.Sensor) } },
                "generic" to { home: Home? -> Device(appState(checkNotNull(home))) { it.firstOf(CardType.Generic) } },
                "vacuum" to { home: Home? -> Device(appState(checkNotNull(home))) { it.firstOf(CardType.Vacuum) } },
                "vacuumOut" to { home: Home? ->
                    Device(appState(checkNotNull(home))) { it.vacuumOut(VacuumPhase.Cleaning) }
                },
                "vacuumPaused" to { home: Home? ->
                    Device(appState(checkNotNull(home))) { it.vacuumOut(VacuumPhase.Paused) }
                },
                "offline" to { home: Home? ->
                    Device(appState(checkNotNull(home))) { sheets ->
                        sheets.firstOrNull { it.card.state == ControlState.Unavailable }
                            ?: sheets.first().run { copy(card = card.copy(state = ControlState.Unavailable)) }
                    }
                },
                "status" to { home: Home? -> Status(appState(checkNotNull(home))) },
                "weather" to { home: Home? -> Weather(appState(checkNotNull(home))) },
                "connection" to { _: Home? -> Connection() },
                "glyphs" to { _: Home? -> Glyphs() },
            ),
            tall = true,
            sheets = setOf("light", "lightOff", "switch", "climate", "cover", "lock", "camera", "sensor", "generic",
                "vacuum", "vacuumOut", "offline", "status", "weather", "connection", "glyphs"),
        ),
    )

@Composable
private fun Frame(content: @Composable () -> Unit) {
    ZuhauseTheme { SheetOnCanvas(content) }
}

// A sheet as the app shows it: its face, the elevated step without a rim, inside its margins on the dimmed canvas.
@Composable
internal fun SheetOnCanvas(content: @Composable () -> Unit) {
    val colours = Zuhause.colours
    BoxWithConstraints(
        modifier =
        Modifier
            .fillMaxWidth()
            .background(colours.bg)
            .background(colours.scrim)
            .padding(vertical = Spacing.l),
        contentAlignment = Alignment.Center,
    ) {
        val face =
            Modifier
                .padding(horizontal = sheetSide(maxWidth))
                .widthIn(max = Sizes.sheetWidth)
                .fillMaxWidth()
                .background(colours.nav, SheetShape)
        Column(face) { content() }
    }
}

private fun List<DetailsSheetUiState>.firstOf(type: CardType): DetailsSheetUiState? =
    firstOrNull { it.card.type == type && it.card.state != ControlState.Unavailable }

// A light that is off: the first the home has, or else the one that shows the most, turned off.
private fun List<DetailsSheetUiState>.lightOff(): DetailsSheetUiState? =
    firstOrNull { (it.card.state as? ControlState.Light)?.isOn == false }
        ?: richestLight()?.run { copy(card = card.copy(state = ControlState.Light(isOn = false))) }

// The light that shows the most of its sheet: one that is on, whose colour shows, and of those the one that can do the
// most.
private fun List<DetailsSheetUiState>.richestLight(): DetailsSheetUiState? =
    filter { it.card.type == CardType.Light && it.card.state != ControlState.Unavailable }.maxByOrNull { sheet ->
        val capabilities = sheet.card.capabilities
        val count =
            listOf(capabilities.canSetBrightness, capabilities.canSetColourTemperature, capabilities.canSetColour)
                .count { can -> can }
        val isOn = (sheet.card.state as? ControlState.Light)?.isOn == true
        count + if (isOn) LIT else 0
    }

// The first robot vacuum out on a run, cleaning or paused as [phase] says, with every action a vacuum can have, so that
// its sheet shows each of its keys that make sense then.
private fun List<DetailsSheetUiState>.vacuumOut(phase: VacuumPhase): DetailsSheetUiState? =
    firstOf(CardType.Vacuum)?.run {
        val fanSpeed = (card.state as? ControlState.Vacuum)?.fanSpeed
        val capabilities = card.capabilities.copy(vacuumActions = VacuumAction.entries.toSet())
        copy(card = card.copy(state = ControlState.Vacuum(phase, fanSpeed), capabilities = capabilities))
    }

// More than any count of capabilities, so a light that is on always comes first.
private const val LIT = 10

@Composable
private fun Device(state: AppState, pick: (List<DetailsSheetUiState>) -> DetailsSheetUiState?) {
    val sheets = checkNotNull(state.layout).statusCards.mapNotNull { detailsSheetUiState(state, it.key) }
    val sheet = checkNotNull(pick(sheets)) { "No card of this kind in this home" }
    Frame {
        SheetFrame(
            title = sheet.card.name,
            subtitle = subtitle(sheet),
            onClose = {},
        ) { DetailsSheet(state = sheet, send = { _, _ -> }, still = { null }) }
    }
}

@Composable
private fun Status(state: AppState) {
    val status = checkNotNull(statusSheetUiState(state))
    Frame {
        SheetFrame(title = stringResource(R.string.status_title), subtitle = status.homeName, onClose = {}) {
            StatusContent(status) { _, _, _ -> }
        }
    }
}

@Composable
private fun Weather(state: AppState) {
    val status = checkNotNull(statusSheetUiState(state))
    Frame {
        SheetFrame(title = stringResource(R.string.weather_title), subtitle = status.homeName, onClose = {}) {
            WeatherContent(weather = checkNotNull(status.weather), isUnavailable = status.isWeatherUnavailable)
        }
    }
}

@Composable
private fun Connection() {
    val (title, message) = connectionTexts(ConnectionNotice.Unreachable(LocalTime.now()))
    Frame {
        SheetFrame(title = title, onClose = {}) { ConnectionMessage(message) }
    }
}

@Composable
private fun Glyphs() {
    Frame {
        SheetFrame(title = tabName(Tab.Music), subtitle = stringResource(R.string.edit_tabs), onClose = {}) {
            Field(stringResource(R.string.edit_tab_glyph)) {
                val music = defaultTabs.first { it.tab == Tab.Music }
                GlyphChoice(glyphs = defaultTabs.glyphsFor(Tab.Music.name), selected = music.glyph, onSelect = {})
            }
        }
    }
}

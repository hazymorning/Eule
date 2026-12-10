package io.github.hazymorning.zuhause.render

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.ConnectionNotice
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.navigation.Tab
import io.github.hazymorning.zuhause.design.navigation.defaultTabs
import io.github.hazymorning.zuhause.design.navigation.glyphsFor
import io.github.hazymorning.zuhause.design.navigation.tabName
import io.github.hazymorning.zuhause.design.settings.GlyphChoice
import io.github.hazymorning.zuhause.design.sheet.LocalSheetDocked
import io.github.hazymorning.zuhause.design.sheet.Sheet
import io.github.hazymorning.zuhause.design.sheet.SheetFrame
import io.github.hazymorning.zuhause.design.sheet.SheetMessage
import io.github.hazymorning.zuhause.design.sheet.isDockedIn
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.ZuhauseTheme
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.Reading
import io.github.hazymorning.zuhause.haclient.VacuumAction
import io.github.hazymorning.zuhause.haclient.VacuumPhase
import io.github.hazymorning.zuhause.sheet.DetailsSheetUiState
import io.github.hazymorning.zuhause.sheet.LocalHistory
import io.github.hazymorning.zuhause.sheet.WeatherContent
import io.github.hazymorning.zuhause.sheet.connectionTexts
import io.github.hazymorning.zuhause.sheet.detailsSheetUiState
import io.github.hazymorning.zuhause.sheet.devicePage
import io.github.hazymorning.zuhause.sheet.weatherGlyph
import io.github.hazymorning.zuhause.sheet.weatherSheetUiState
import io.github.hazymorning.zuhause.sheet.weatherSubtitle
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.sin

// The sheets on the live home, each whole in its frame on the dimmed canvas, however tall: in the app a taller one
// scrolls under its head. A device sheet is the first of its type, its details folded as it opens, the light the one
// that takes the most, "lightOff" one that is off and "switchOn" the first switch turned on; "lightDetails", a light
// that holds others where the home has one, and "climateDetails" unfold their details, and "vacuumSuction" the
// vacuum's, with its suction unfolded too; with nothing unavailable, "offline" shows the first device as if it were;
// "glyphs" is the sheet of Music's tab in edit mode. What a device measured over the day is a calm day's curve, as the
// home has no history to give a render.
val sheetSpecimens: List<Specimen> =
    listOf(
        Specimen(
            name = "sheet",
            states =
            mapOf(
                "light" to { home: Home? -> Device(appState(checkNotNull(home))) { it.richestLight() } },
                "lightDetails" to { home: Home? ->
                    Device(appState(checkNotNull(home)), isUnfolded = true) { it.lightGroup() }
                },
                "lightOff" to { home: Home? -> Device(appState(checkNotNull(home))) { it.lightOff() } },
                "switch" to { home: Home? -> Device(appState(checkNotNull(home))) { it.firstOf(CardType.Switch) } },
                "switchOn" to { home: Home? -> Device(appState(checkNotNull(home))) { it.switchOn() } },
                "climate" to { home: Home? -> Device(appState(checkNotNull(home))) { it.firstOf(CardType.Climate) } },
                "climateDetails" to { home: Home? ->
                    Device(appState(checkNotNull(home)), isUnfolded = true) { it.firstOf(CardType.Climate) }
                },
                "cover" to { home: Home? -> Device(appState(checkNotNull(home))) { it.firstOf(CardType.Cover) } },
                "lock" to { home: Home? -> Device(appState(checkNotNull(home))) { it.firstOf(CardType.Lock) } },
                "scene" to { home: Home? -> Device(appState(checkNotNull(home))) { it.firstOf(CardType.Scene) } },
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
                "vacuumSuction" to { home: Home? ->
                    Device(appState(checkNotNull(home)), isUnfolded = true) { it.firstOf(CardType.Vacuum) }
                },
                "offline" to { home: Home? ->
                    Device(appState(checkNotNull(home))) { sheets ->
                        sheets.firstOrNull { it.card.state == ControlState.Unavailable }
                            ?: sheets.first().run { copy(card = card.copy(state = ControlState.Unavailable)) }
                    }
                },
                "weather" to { home: Home? -> Weather(appState(checkNotNull(home))) },
                "connection" to { _: Home? -> Connection() },
                "glyphs" to { _: Home? -> Glyphs() },
            ),
            tall = true,
            sheets =
            setOf(
                "light", "lightDetails", "lightOff", "switch", "switchOn", "climate", "climateDetails", "cover", "lock",
                "scene", "camera", "sensor", "generic", "vacuum", "vacuumOut", "vacuumSuction", "offline", "weather",
                "connection", "glyphs",
            ),
            pictures = setOf("camera"),
            taps = mapOf("vacuumSuction" to listOf(TestTags.SUCTION)),
        ),
    )

@Composable
private fun Frame(content: @Composable () -> Unit) {
    ZuhauseTheme { SheetOnCanvas(content) }
}

// A sheet as the app shows it on the dimmed canvas: on a phone docked on its foot across its whole width, else floating
// over its foot an item's gap off its sides and its foot, a sheet's width wide; its frame drawing its face and its
// shadow, with room over it for that shadow.
@Composable
internal fun SheetOnCanvas(content: @Composable () -> Unit) {
    val colours = Zuhause.colours
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val isDocked = isDockedIn(maxWidth)
        val gap = if (isDocked) 0.dp else Spacing.item
        Box(
            modifier =
            Modifier
                .fillMaxWidth()
                .background(colours.bg)
                .background(colours.scrim)
                .padding(start = gap, top = Spacing.section, end = gap, bottom = gap),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val width = if (isDocked) Modifier else Modifier.widthIn(max = Sizes.sheetWidth)
            Column(width.fillMaxWidth()) {
                CompositionLocalProvider(LocalSheetDocked provides isDocked) { content() }
            }
        }
    }
}

// The vacuum's sheet as the app opens it over a screen, which it dims.
@Composable
internal fun SheetOverScreen(state: AppState) {
    val sheets = checkNotNull(state.layout).statusCards.mapNotNull { detailsSheetUiState(state, it.key) }
    val sheet = sheets.firstOf(CardType.Vacuum) ?: sheets.first()
    val page = devicePage(state = sheet, send = { _, _ -> }, still = { null })
    Sheet(
        title = page.title,
        subtitle = page.subtitle,
        glyph = page.glyph,
        isActive = page.isActive,
        headEnd = page.headEnd,
        foot = page.foot,
        details = page.details,
        onDismiss = {},
        content = page.content,
    )
}

private fun List<DetailsSheetUiState>.firstOf(type: CardType): DetailsSheetUiState? =
    firstOrNull { it.card.type == type && it.card.state != ControlState.Unavailable }

// A light that is off: the first the home has, or else the one that shows the most, turned off.
private fun List<DetailsSheetUiState>.lightOff(): DetailsSheetUiState? =
    firstOrNull { (it.card.state as? ControlState.Light)?.isOn == false }
        ?: richestLight()?.run { copy(card = card.copy(state = ControlState.Light(isOn = false))) }

// The first switch, turned on.
private fun List<DetailsSheetUiState>.switchOn(): DetailsSheetUiState? =
    firstOf(CardType.Switch)?.run { copy(card = card.copy(state = ControlState.Switch(isOn = true))) }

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

// The first light that holds others, whose Details list them; else the light that takes the most, which has none.
private fun List<DetailsSheetUiState>.lightGroup(): DetailsSheetUiState? =
    firstOrNull { it.card.type == CardType.Light && it.included.isNotEmpty() } ?: richestLight()

// More than any count of capabilities, so a light that is on always comes first.
private const val LIT = 10

@Composable
private fun Device(
    state: AppState,
    isUnfolded: Boolean = false,
    pick: (List<DetailsSheetUiState>) -> DetailsSheetUiState?,
) {
    val sheets = checkNotNull(state.layout).statusCards.mapNotNull { detailsSheetUiState(state, it.key) }
    val sheet = checkNotNull(pick(sheets)) { "No card of this kind in this home" }
    CompositionLocalProvider(LocalHistory provides { _, since -> aDay(since) }) {
        Frame {
            val page = devicePage(state = sheet, send = { _, _ -> }, still = { null })
            SheetFrame(
                title = page.title,
                subtitle = page.subtitle,
                glyph = page.glyph,
                isActive = page.isActive,
                headEnd = page.headEnd,
                foot = page.foot,
                details = page.details,
                isUnfolded = isUnfolded,
                content = page.content,
            )
        }
    }
}

// A room's temperature over a day from [since], every quarter of an hour: coolest before dawn, warmest in the
// afternoon, with a little unrest.
private fun aDay(since: Instant): List<Reading> =
    (0..DAY_QUARTERS).map { quarter ->
        val time = since.plus(Duration.ofMinutes(quarter * MINUTES_A_QUARTER))
        val clock = time.atZone(ZoneId.systemDefault())
        val hourOfDay = clock.hour + clock.minute / MINUTES_AN_HOUR
        val warmth = sin((hourOfDay - WARMEST + HOURS_A_DAY / 4) / HOURS_A_DAY * 2 * PI)
        Reading(time = time.toEpochMilli(), value = MEAN + SWING * warmth + UNREST * sin(quarter * WOBBLE))
    }

private const val DAY_QUARTERS = 96
private const val MINUTES_A_QUARTER = 15L
private const val MINUTES_AN_HOUR = 60.0
private const val HOURS_A_DAY = 24.0
private const val WARMEST = 15.0
private const val MEAN = 20.4
private const val SWING = 1.3
private const val UNREST = 0.12
private const val WOBBLE = 0.7

@Composable
private fun Weather(state: AppState) {
    val shown = checkNotNull(weatherSheetUiState(state))
    Frame {
        val weather = checkNotNull(shown.weather)
        SheetFrame(
            title = stringResource(R.string.weather_title),
            glyph = weatherGlyph(weather.condition),
            subtitle = weatherSubtitle(shown.homeName, weather, shown.isWeatherUnavailable),
        ) {
            WeatherContent(weather = weather)
        }
    }
}

@Composable
private fun Connection() {
    val (title, message) = connectionTexts(ConnectionNotice.Unreachable(LocalTime.now()))
    Frame {
        SheetFrame(title = title, glyph = Glyph.Offline) { SheetMessage(message) }
    }
}

@Composable
private fun Glyphs() {
    Frame {
        val music = defaultTabs.first { it.tab == Tab.Music }
        SheetFrame(title = tabName(Tab.Music), glyph = music.glyph, subtitle = stringResource(R.string.edit_glyph)) {
            GlyphChoice(glyphs = defaultTabs.glyphsFor(Tab.Music.name), selected = music.glyph, onSelect = {})
        }
    }
}

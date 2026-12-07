package io.github.hazymorning.zuhause.feature.now

import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Urgency
import io.github.hazymorning.zuhause.design.theme.WeatherTone
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlKind
import io.github.hazymorning.zuhause.haclient.PendingUpdate
import io.github.hazymorning.zuhause.haclient.Repair
import io.github.hazymorning.zuhause.haclient.RepairSeverity
import io.github.hazymorning.zuhause.haclient.Weather
import io.github.hazymorning.zuhause.haclient.WeatherCondition
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "de")
class NowWordsTest {
    private val words = NowWords(RuntimeEnvironment.getApplication().resources, ZoneOffset.UTC, is24Hour = true)

    @Test
    fun `a notification reads its title over its message, and a plain one is a notification`() {
        val note = entry("s:1", Subject.Note(title = "", message = "Die Waschmaschine ist fertig"))
        assertEquals(listOf("Benachrichtigung", "Die Waschmaschine ist fertig"), lines(note))
        val titled = entry("s:2", Subject.Note(title = "Post", message = ""), at = minutes(-5))
        assertEquals(listOf("Post", "vor 5 Min."), lines(titled))
    }

    @Test
    fun `an update tells its version, by its title or else its name without the word update`() {
        val firmware = update(title = null, name = "Flur Licht Firmware update", latest = "1.4")
        val named = entry("u", Subject.Update(firmware))
        assertEquals(listOf("Flur Licht Firmware", "Update 1.4 verfügbar"), lines(named))
        val core = entry("c", Subject.Update(update(title = "Home Assistant Core", name = "x", latest = null)))
        assertEquals(listOf("Home Assistant Core", "Update verfügbar"), lines(core))
    }

    @Test
    fun `a repair tells when it stops working, else the integration it is of`() {
        val repair = Repair("hue", "1", RepairSeverity.Warning, "Bridge veraltet", "Philips Hue", "2027.2", NOW)
        val breaking = lines(entry("i", Subject.Issue(repair)))
        assertEquals(listOf("Bridge veraltet", "Funktioniert ab 2027.2 nicht mehr"), breaking)
        val plain = repair.copy(breaksIn = null)
        assertEquals(listOf("Bridge veraltet", "Philips Hue"), lines(entry("i", Subject.Issue(plain))))
    }

    @Test
    fun `batteries, alarms and openings read their names over their state`() {
        val battery = entry("b", Subject.Battery("Rauchmelder Flur", 18))
        assertEquals(listOf("Rauchmelder Flur", "18\u00A0%"), lines(battery))
        val water = entry("w", Subject.Alarm("Keller", ControlKind.Moisture))
        assertEquals(listOf("Keller", "Wasser erkannt"), lines(water))
        assertEquals(listOf("Bad", "Offen"), lines(entry("o", Subject.Open("Bad", ControlKind.Window))))
    }

    @Test
    fun `rain ahead tells the hour it starts and how likely it is, and the open windows while it rains`() {
        val ahead = entry("wx", wet(WetKind.Rain, chance = 70), at = minutes(240), isPast = false)
        assertEquals(listOf("Regen ab 14 Uhr", "70\u00A0% Wahrscheinlichkeit"), lines(ahead))
        val thunder = entry("wx", wet(WetKind.Thunder), at = minutes(90), isPast = false)
        assertEquals(listOf("Gewitter ab 11 Uhr", "in 2 Std."), lines(thunder))
        val now = entry("wx", wet(WetKind.Snow, isNow = true, windows = 2), at = minutes(-3))
        assertEquals(listOf("Es schneit", "2 Fenster offen"), lines(now))
        val frost = entry("fr", Subject.Frost(low = -2.4), at = minutes(17 * 60), isPast = false)
        assertEquals(listOf("Frost ab 3 Uhr", "Tiefstwert −2°"), lines(frost))
    }

    @Test
    fun `a group tells how many and where`() {
        val places = listOf("Bad", "Küche", "Flur", "Büro", "Keller")
        val group = entry("g", Subject.Group(Alike.Window, 5, places))
        assertEquals(listOf("5 Fenster offen", "Bad, Küche, Flur, Büro +1"), lines(group))
        assertEquals("2 Batterien schwach", words.title(entry("g", Subject.Group(Alike.Battery, 2, emptyList()))))
    }

    @Test
    fun `within a minute what happened was just now and what is due comes in a moment`() {
        val note = entry("s", Subject.Note("Post", ""), at = NOW.minusSeconds(20))
        assertEquals("gerade eben", words.time(note, NOW))
        assertEquals("gleich", words.time(note.copy(at = NOW.plusSeconds(20), isPast = false), NOW))
        assertEquals("gerade eben", words.time(note.copy(at = NOW.plusSeconds(600)), NOW))
    }

    @Test
    fun `the weather now reads its weather before its temperature, or that it is out of reach`() {
        assertEquals("Jetzt", words.now())
        assertEquals(listOf("Bewölkt", "5°"), words.weatherNow(WEATHER, isUnavailable = false))
        assertEquals(listOf("Nicht erreichbar"), words.weatherNow(WEATHER, isUnavailable = true))
    }

    @Test
    fun `the weather ahead reads its part of the day, its weather and its temperatures, clear by night`() {
        val today = LocalDate.of(2026, 12, 7)
        assertEquals("Heute Abend", words.ahead(Ahead.ThisEvening, today))
        assertEquals("Morgen früh", words.ahead(Ahead.TomorrowMorning, today))
        assertEquals("Morgen", words.ahead(Ahead.Day(today.plusDays(1)), today))
        assertEquals("Heute", words.ahead(Ahead.Day(today), today))
        val evening = Outlook(Ahead.ThisEvening, WeatherCondition.Cloudy, low = -1, high = 3)
        assertEquals(listOf("Bewölkt", "−1 bis 3°"), words.outlook(evening))
        val night = Outlook(Ahead.Tonight, WeatherCondition.Sunny, low = 2, high = 2, isNight = true)
        assertEquals(listOf("Klar", "2°"), words.outlook(night))
    }

    @Test
    fun `the head's slides read as a screen reader hears them, with how many entries there are`() {
        val window = entry("a", Subject.Open("Bad", ControlKind.Window), severity = Severity.Warning)
        val door = entry("b", Subject.Open("Küche", ControlKind.Door))
        val tonight = Outlook(Ahead.Tonight, WeatherCondition.PartlyCloudy, low = 1, high = 3, isNight = true)
        val state =
            NowState(listOf(window, door), isKnown = true, weather = WEATHER, outlook = listOf(tonight), now = NOW)
        val slides = headSlides(state, words, LocalDate.of(2026, 12, 7))
        val open = slides.getValue("a")
        assertEquals("Bad, Offen, 2 Benachrichtigungen", open.description)
        assertEquals(Glyph.Window, open.glyph)
        assertEquals(listOf(Urgency.Warning, WeatherTone.Plain), listOf(open.urgency, open.tone))
        val weather = slides.getValue("weather:now")
        assertEquals(listOf("Jetzt", "Bewölkt · 5°"), listOf(weather.title, weather.text))
        val night = slides.getValue("weather:Tonight")
        assertEquals(listOf("Heute Nacht", "Teils bewölkt · 1 bis 3°"), listOf(night.title, night.text))
        assertEquals(Glyph.WeatherPartlyCloudyNight, night.glyph)
    }

    @Test
    @Config(qualifiers = "en")
    fun `in English the hours and the parts of the day read as English has them`() {
        val english = NowWords(RuntimeEnvironment.getApplication().resources, ZoneOffset.UTC, is24Hour = false)
        val rain = entry("wx", wet(WetKind.Rain, chance = 70), at = minutes(240), isPast = false)
        assertEquals(listOf("Rain from 2 PM", "70% chance"), listOf(english.title(rain), english.text(rain, NOW)))
        assertEquals("This evening", english.ahead(Ahead.ThisEvening, LocalDate.of(2026, 12, 7)))
        val evening = Outlook(Ahead.ThisEvening, WeatherCondition.Cloudy, low = -1, high = 3)
        assertEquals(listOf("Cloudy", "−1 to 3°"), english.outlook(evening))
    }

    private fun lines(entry: NowEntry): List<String?> = listOf(words.title(entry), words.text(entry, NOW))

    private fun wet(kind: WetKind, isNow: Boolean = false, chance: Int? = null, windows: Int = 0) =
        Subject.Wet(kind, isNow = isNow, chance = chance, openWindows = windows)

    private fun update(title: String?, name: String, latest: String?) =
        PendingUpdate(
            id = ControlId("update.x"),
            title = title,
            name = name,
            installed = "1.3",
            latest = latest,
            isInstalling = false,
            progress = null,
            canInstall = true,
            installsItself = false,
            device = null,
            changedAt = null,
        )
}

private val WEATHER =
    Weather(
        control = ControlId("weather.home"),
        condition = WeatherCondition.Cloudy,
        temperature = 5.0,
        temperatureUnit = "°C",
        daily = emptyList(),
        hourly = emptyList(),
    )

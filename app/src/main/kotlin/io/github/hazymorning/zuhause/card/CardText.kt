package io.github.hazymorning.zuhause.card

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.card.percentOf
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.CommandError
import io.github.hazymorning.zuhause.haclient.ControlKind
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.CoverPhase
import io.github.hazymorning.zuhause.haclient.LockPhase
import io.github.hazymorning.zuhause.haclient.MediaPhase
import io.github.hazymorning.zuhause.haclient.VacuumPhase
import io.github.hazymorning.zuhause.rememberToday
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/**
 * The status line of a card: its state in a few words; a scene's, when it last ran ("Last run 22:14"), so that a tap on
 * it shows that it ran, and before its first run what it is.
 */
@Composable
fun status(card: CardUiState): String =
    when {
        card.state == ControlState.Unavailable -> stringResource(R.string.connection_unreachable)
        card.type == CardType.Scene -> card.lastRun?.let { stringResource(R.string.card_last_run, since(it)) }
            ?: stringResource(R.string.card_scene)
        card.type == CardType.Camera -> stringResource(R.string.card_camera)
        else -> controlStatus(card.state, card.kind, card.unit)
    }

/**
 * The state a device's sheet tells in its head: its card's [status], but for what a control on the sheet shows itself.
 * A lamp whose slider shows its brightness is on or off; a blind whose slider shows how far it is open is open or
 * closed, or on its way; a thermostat, whose tabs show whether it is off, tells what its room measures.
 */
@Composable
fun sheetStatus(card: CardUiState): String {
    val state = card.state
    val capabilities = card.capabilities
    val measured = (state as? ControlState.Climate)?.temperature
    return when {
        state is ControlState.Light && capabilities.canSetBrightness -> onOff(state.isOn)
        state is ControlState.Cover && capabilities.canSetPosition -> coverPhase(state.phase)
        measured != null -> Formats.measuredTemperature(measured, LocalConfiguration.current.locales[0])
        else -> status(card)
    }
}

/**
 * The second line of a card across the whole row, which has room for more: its state in words, and for a state that
 * lasts, such as a light that is on or a door that is closed, since when it is so ("On since 18:20"). A reading, such
 * as a temperature, is its value alone, as it changes all the time.
 */
@Composable
fun wideStatus(card: CardUiState): String {
    val words = status(card)
    val since = card.changedAt?.takeIf { card.type in lasting && !card.isPending }?.let { since(it) }
    return if (since == null) words else stringResource(R.string.card_since, words, since)
}

// The types whose state lasts until something changes it, so that since when it is so tells something.
private val lasting =
    setOf(CardType.Light, CardType.Switch, CardType.Cover, CardType.Lock, CardType.Detector, CardType.Vacuum)

// When a state began, as short as it reads: the time today, "yesterday", the weekday within the week, else the date.
@Composable
private fun since(at: Instant): String {
    val locale = LocalConfiguration.current.locales[0]
    val zone = ZoneId.systemDefault()
    val today = rememberToday(zone)
    val then = at.atZone(zone)
    val day = then.toLocalDate()
    return when {
        !day.isBefore(today) -> {
            Formats.timeOfDay(then.toLocalTime(), locale, DateFormat.is24HourFormat(LocalContext.current))
        }

        day == today.minusDays(1) -> {
            stringResource(R.string.card_yesterday)
        }

        day.isAfter(today.minusDays(WEEK)) -> {
            day.dayOfWeek.getDisplayName(TextStyle.FULL_STANDALONE, locale)
        }

        else -> {
            DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, DAY_AND_MONTH), locale).format(day)
        }
    }
}

private const val WEEK = 7L

// A date as short as the phone's language writes its day and month: "3 Dec", "3. Dez.".
private const val DAY_AND_MONTH = "dMMM"

/** A control's [state] in a few words: a card's status, a row of a sheet. */
@Composable
fun controlStatus(state: ControlState, kind: ControlKind?, unit: String?): String {
    val locale = LocalConfiguration.current.locales[0]
    return when (state) {
        is ControlState.Light -> lightStatus(state, locale)
        is ControlState.Switch -> onOff(state.isOn)
        is ControlState.Climate -> climateStatus(state, locale)
        is ControlState.Cover -> coverStatus(state, locale)
        is ControlState.Lock -> lockStatus(state.phase)
        is ControlState.Media -> mediaStatus(state)
        is ControlState.Detector -> detectorStatus(kind, state.isDetected)
        is ControlState.Value -> valueStatus(state, unit, locale)
        is ControlState.Vacuum -> vacuumStatus(state.phase)
        is ControlState.Calendar -> state.event?.title ?: stringResource(R.string.card_unknown)
        ControlState.Unavailable -> stringResource(R.string.connection_unreachable)
        ControlState.Unknown -> stringResource(R.string.card_unknown)
    }
}

private fun valueStatus(value: ControlState.Value, unit: String?, locale: Locale): String {
    val number = value.number ?: return value.text
    return Formats.valueWithUnit(value = number, unit = unit, precision = null, locale = locale)
}

@Composable
private fun onOff(isOn: Boolean): String = stringResource(if (isOn) R.string.card_on else R.string.card_off)

@Composable
private fun lightStatus(light: ControlState.Light, locale: Locale): String {
    val brightness = light.brightness
    return if (light.isOn && brightness != null) Formats.percentage(brightness, locale) else onOff(light.isOn)
}

@Composable
private fun climateStatus(climate: ControlState.Climate, locale: Locale): String {
    val current = climate.temperature
    return when {
        !climate.isOn -> stringResource(R.string.card_off)
        current != null -> Formats.measuredTemperature(current, locale)
        else -> stringResource(R.string.card_on)
    }
}

@Composable
private fun coverStatus(cover: ControlState.Cover, locale: Locale): String {
    val position = cover.position
    val isPart = cover.phase == CoverPhase.Open && position != null && position < percentOf(1f)
    return if (isPart) {
        stringResource(R.string.card_open_percent, Formats.percentage(checkNotNull(position), locale))
    } else {
        coverPhase(cover.phase)
    }
}

// How a cover stands or moves, in a word.
@Composable
private fun coverPhase(phase: CoverPhase): String =
    when (phase) {
        CoverPhase.Opening -> stringResource(R.string.card_opening)
        CoverPhase.Closing -> stringResource(R.string.card_closing)
        CoverPhase.Closed -> stringResource(R.string.card_closed)
        CoverPhase.Open -> stringResource(R.string.card_open)
    }

@Composable
private fun lockStatus(phase: LockPhase): String =
    stringResource(
        when (phase) {
            LockPhase.Locked -> R.string.card_locked
            LockPhase.Unlocked -> R.string.card_unlocked
            LockPhase.Locking -> R.string.card_locking
            LockPhase.Unlocking, LockPhase.Opening -> R.string.card_unlocking
            LockPhase.Jammed -> R.string.card_jammed
            LockPhase.Open -> R.string.card_open
        },
    )

@Composable
private fun mediaStatus(media: ControlState.Media): String =
    when (media.phase) {
        MediaPhase.Playing -> media.title ?: stringResource(R.string.card_playing)
        MediaPhase.Paused -> stringResource(R.string.card_paused)
        MediaPhase.Idle -> stringResource(R.string.card_idle)
        MediaPhase.Off -> stringResource(R.string.card_off)
    }

@Composable
private fun vacuumStatus(phase: VacuumPhase): String =
    stringResource(
        when (phase) {
            VacuumPhase.Cleaning -> R.string.card_cleaning
            VacuumPhase.Docked -> R.string.card_docked
            VacuumPhase.Idle -> R.string.card_idle
            VacuumPhase.Paused -> R.string.card_paused
            VacuumPhase.Returning -> R.string.card_returning
            VacuumPhase.Error -> R.string.card_fault
        },
    )

// What a detector says when it detects and when not; smoke, gas and the rest raise an alarm.
@Composable
private fun detectorStatus(kind: ControlKind?, isDetected: Boolean): String {
    val (detected, clear) = detectorTexts[kind] ?: (R.string.card_alarm to R.string.card_no_alarm)
    return stringResource(if (isDetected) detected else clear)
}

private val detectorTexts =
    mapOf(
        ControlKind.Door to (R.string.card_open to R.string.card_closed),
        ControlKind.Window to (R.string.card_open to R.string.card_closed),
        ControlKind.GarageDoor to (R.string.card_open to R.string.card_closed),
        ControlKind.Opening to (R.string.card_open to R.string.card_closed),
        ControlKind.Moisture to (R.string.card_water to R.string.card_dry),
        ControlKind.Motion to (R.string.card_motion to R.string.card_no_motion),
        ControlKind.Occupancy to (R.string.card_occupied to R.string.card_vacant),
        ControlKind.Presence to (R.string.card_present to R.string.card_away),
    )

/** Why a command on a card did not take effect, in the card's status line. */
@Composable
fun errorText(error: CommandError): String =
    when (error) {
        CommandError.NotConnected -> stringResource(R.string.card_error_not_connected)
        CommandError.ConnectionLost -> stringResource(R.string.card_error_connection_lost)
        CommandError.TimedOut -> stringResource(R.string.card_error_timed_out)
        CommandError.NoEffect -> stringResource(R.string.card_error_no_effect)
        is CommandError.Rejected -> error.reason ?: stringResource(R.string.card_error_rejected)
    }

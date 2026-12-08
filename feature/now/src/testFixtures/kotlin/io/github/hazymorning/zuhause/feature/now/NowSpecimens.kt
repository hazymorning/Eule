package io.github.hazymorning.zuhause.feature.now

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.hazymorning.zuhause.design.sheet.SheetFrame
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlKind
import io.github.hazymorning.zuhause.haclient.Notification
import io.github.hazymorning.zuhause.haclient.PendingUpdate
import io.github.hazymorning.zuhause.haclient.Weather
import java.time.Duration
import java.time.Instant

/** How the list of what is going on now shows in a render. */
public enum class NowListShown {
    /**
     * Rain ahead while two windows are open, the terrace door open, a notification too long for its row, an update the
     * administrator may install and a weak battery: five entries, over the weather now.
     */
    Several,

    /** The same while the update installs, 45 % of the way. */
    Installing,

    /** Only the notification, which no "Dismiss all" follows. */
    One,
}

/**
 * The list of what is going on now as [shown] says, over the [weather] now where there is one, in its sheet's frame,
 * as the list's own code lays it out.
 */
@Composable
public fun NowListSpecimen(weather: Weather?, shown: NowListShown) {
    val now = remember { Instant.now() }
    val entries =
        when (shown) {
            NowListShown.Several -> several(now, isInstalling = false)
            NowListShown.Installing -> several(now, isInstalling = true)
            NowListShown.One -> listOf(note(now))
        }
    val state = NowState(entries = entries, isKnown = true, weather = weather, isAdmin = true, now = now)
    val words = rememberNowWords()
    SheetFrame(
        title = words.name(),
        subtitle = words.listSubtitle(state),
        actions = dismissAll(state, onDismiss = {}),
        onClose = {},
    ) {
        NowRows(
            state = state,
            words = words,
            opener = { {} },
            onWeather = {},
            onDismiss = {},
            asked = emptySet(),
            onInstall = { _, _ -> },
        )
    }
}

/** The row of what Home's head tells in Settings, as the user finds it at first: every topic on. */
@Composable
public fun NowSetUpRowSpecimen() {
    NowSetUpRow(seen = shownTopics(NowChoices()).size, onOpen = {})
}

/**
 * The page of what Home's head tells: as the user finds it at first ([hasChosen] false), or once they turned
 * notifications off and weak batteries on.
 */
@Composable
public fun NowSettingsSpecimen(hasChosen: Boolean) {
    val now = remember { Instant.now() }
    val choices =
        if (hasChosen) {
            NowChoices().with(NowTopic.System, isOn = false).with(NowTopic.Batteries, isOn = true)
        } else {
            NowChoices()
        }
    NowSettingsScreen(
        state = NowState(isKnown = true, choices = choices, now = now),
        onChoice = { _, _ -> },
        contentPadding = PaddingValues(),
    )
}

private fun several(now: Instant, isInstalling: Boolean): List<NowEntry> =
    listOf(
        NowEntry(
            key = "weather:rain",
            topic = NowTopic.Weather,
            subject = Subject.Wet(WetKind.Rain, isNow = false, chance = RAIN_CHANCE, openWindows = OPEN_WINDOWS),
            severity = Severity.Warning,
            at = now.plus(Duration.ofHours(2)),
            isPast = false,
        ),
        NowEntry(
            key = "open:binary_sensor.terrace_door",
            topic = NowTopic.Openings,
            subject = Subject.Open(TERRACE_DOOR, ControlKind.Door),
            at = now.minus(Duration.ofMinutes(OPEN_FOR)),
            control = ControlId("binary_sensor.terrace_door"),
            signature = "on",
        ),
        note(now),
        update(now, isInstalling),
        NowEntry(
            key = "battery:sensor.hall_motion_battery",
            topic = NowTopic.Batteries,
            subject = Subject.Battery(HALL_MOTION, BATTERY),
            control = ControlId("sensor.hall_motion_battery"),
            signature = "low",
        ),
    )

private fun note(now: Instant): NowEntry {
    val notification =
        Notification(id = "laundry", title = LAUNDRY, message = LAUNDRY_DONE, createdAt = now.minusSeconds(NOTE_AGE))
    return NowEntry(
        key = "note:laundry",
        topic = NowTopic.System,
        subject = Subject.Note(LAUNDRY, LAUNDRY_DONE),
        at = notification.createdAt,
        server = ServerDismissal.Note(notification),
    )
}

private fun update(now: Instant, isInstalling: Boolean): NowEntry {
    val update =
        PendingUpdate(
            id = ControlId("update.home_assistant_core_update"),
            title = "Home Assistant Core",
            name = "Home Assistant Core Update",
            installed = "2026.11.3",
            latest = "2026.12.0",
            isInstalling = isInstalling,
            progress = INSTALLED.takeIf { isInstalling },
            canInstall = true,
            installsItself = false,
            device = null,
            changedAt = now.minus(Duration.ofHours(UPDATE_AGE)),
        )
    return NowEntry(
        key = "update:${update.id.value}",
        topic = NowTopic.Updates,
        subject = Subject.Update(update),
        at = update.changedAt,
        server = ServerDismissal.Skip(update),
    )
}

private const val RAIN_CHANCE = 80
private const val OPEN_WINDOWS = 2
private const val OPEN_FOR = 40L
private const val TERRACE_DOOR = "Terrassentür"
private const val LAUNDRY = "Waschmaschine"
private const val LAUNDRY_DONE =
    "Die Wäsche ist fertig. Bitte bald ausräumen, damit sie nicht zu lange in der feuchten Trommel liegt."
private const val NOTE_AGE = 25L * 60
private const val UPDATE_AGE = 3L
private const val INSTALLED = 45
private const val HALL_MOTION = "Bewegungsmelder Flur"
private const val BATTERY = 12

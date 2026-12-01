package io.github.hazymorning.zuhause.design.component

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.R

/**
 * What a card's state line says, and how (components 3.2, 3.3); a [lead] (a favourite's room, an
 * unavailable sensor's name) comes before the text as lead and value (components 0.4). A text that
 * [isName] (a sensor's name) is cut at two lines; any other text is a state value and never cut.
 */
internal class StateLine(
    val text: String,
    val lead: String? = null,
    val isPending: Boolean = false,
    val isError: Boolean = false,
    val isName: Boolean = false,
) {
    /** Neither pending nor an error: the card's settled state. */
    val isPlain: Boolean get() = !isPending && !isError

    /**
     * On Home the room comes first ("Living Room · 75%"); a wide or large favourite whose aside
     * shows the value, and a card with no state line (a scene at rest), shows only the room.
     */
    fun inRoom(room: String?, hasAside: Boolean): StateLine =
        when {
            room == null -> this

            // A scene at rest has no state line: its room alone is the line (screens 1.4).
            (hasAside || text.isEmpty()) && isPlain -> StateLine(text = room, isName = true)

            else -> StateLine(text = text, lead = room, isPending = isPending, isError = isError, isName = isName)
        }
}

/**
 * The line a card shows: a short message ("Not connected", "Hold to unlock") while it lasts, "Keep
 * holding" during a hold, else this line, after the room on Home.
 */
@Composable
internal fun StateLine.shown(
    message: CardMessage,
    room: String?,
    hasAside: Boolean = false,
    isHolding: Boolean = false,
): StateLine =
    when {
        message.text != null -> StateLine(text = message.text.orEmpty())
        isHolding -> StateLine(text = stringResource(R.string.card_lock_keep_holding))
        else -> inRoom(room = room, hasAside = hasAside)
    }

/** The line of a card in [condition]: unavailable, its [error], [pending] while pending, else [settled]. */
@Composable
internal fun cardLine(
    condition: CardCondition,
    settled: String,
    pending: String? = null,
    @StringRes error: Int = R.string.card_error,
): StateLine =
    when {
        condition.isUnavailable -> StateLine(text = stringResource(R.string.card_unavailable))
        condition.isError -> StateLine(text = stringResource(error), isError = true)
        condition.isPending && pending != null -> StateLine(text = pending, isPending = true)
        else -> StateLine(text = settled)
    }

/** "On", "Off", or "Unknown" while Home Assistant has no value. */
@Composable
internal fun onOffText(isOn: Boolean?): String =
    stringResource(
        when (isOn) {
            true -> R.string.card_on
            false -> R.string.card_off
            null -> R.string.card_unknown
        },
    )

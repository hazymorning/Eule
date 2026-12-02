package io.github.hazymorning.zuhause.card

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.Timing
import io.github.hazymorning.zuhause.design.media.CameraCard
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.sheet.LocalSheets
import io.github.hazymorning.zuhause.sheet.SheetKey
import java.time.Instant
import java.time.ZoneId

/**
 * A camera's card: its latest still, fetched at once and whenever it is `Timing.stillRefresh` old while the card is on
 * screen, with the time it was taken; a tap opens the camera's sheet with a larger one. [isWide] spans the row, and
 * [isCompact], [isEditing] and [note] are as on any card.
 */
@Composable
internal fun CameraCard(
    card: CardUiState,
    modifier: Modifier,
    isWide: Boolean,
    isCompact: Boolean,
    isEditing: Boolean,
    note: String?,
) {
    val sheets = LocalSheets.current
    val isOffline = card.state == ControlState.Unavailable
    val state =
        rememberStill(
            control = card.main,
            every = Timing.stillRefresh,
            fetch = LocalStills.current,
            isActive = !isOffline,
        )
    val still = state.still
    val taken = still?.let { stillTime(it) }
    CameraCard(
        name = card.name,
        caption =
        note ?: when {
            isOffline -> stringResource(R.string.connection_unreachable)
            taken != null -> taken
            state.isMissing -> stringResource(R.string.card_camera_none)
            else -> stringResource(R.string.card_camera)
        },
        still = still?.image,
        onTap = { sheets.open(SheetKey.Details(card.key)) },
        modifier = modifier.testTag(TestTags.card(card.main.value)),
        description = taken?.let { stringResource(R.string.card_camera_still, card.name, it) },
        isWide = isWide,
        isCompact = isCompact,
        isOffline = isOffline,
        isEditing = isEditing,
    )
}

/** The time of day [still] was taken, as the phone shows times. */
@Composable
internal fun stillTime(still: Still): String {
    val time = Instant.ofEpochMilli(still.takenAt).atZone(ZoneId.systemDefault()).toLocalTime()
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    return Formats.timeOfDay(time, LocalConfiguration.current.locales[0], is24Hour)
}

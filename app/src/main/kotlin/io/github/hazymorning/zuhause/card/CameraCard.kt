package io.github.hazymorning.zuhause.card

import android.text.format.DateFormat
import androidx.compose.animation.Crossfade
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
import io.github.hazymorning.zuhause.design.card.CardAction
import io.github.hazymorning.zuhause.design.card.CardForm
import io.github.hazymorning.zuhause.design.card.CardLook
import io.github.hazymorning.zuhause.design.card.DeviceCard
import io.github.hazymorning.zuhause.design.media.CameraCard
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.sheet.LocalSheets
import io.github.hazymorning.zuhause.sheet.SheetKey
import java.time.Instant
import java.time.ZoneId

/**
 * A camera's card: the device card until a still has come, then the still, fetched at once and again whenever it is
 * `Timing.stillRefresh` old while the card is on screen, with the time it was taken; a tap opens the camera's sheet
 * with a larger one. While the camera cannot be reached it is the device card again, and so it is on one line ([form]),
 * too narrow for a still. [isEditing] is as on any card.
 */
@Composable
internal fun CameraCard(card: CardUiState, modifier: Modifier, isEditing: Boolean, form: CardForm = CardForm.Tile) {
    val sheets = LocalSheets.current
    val open = { sheets.open(SheetKey.Details(card.key)) }
    val isOffline = card.state == ControlState.Unavailable
    val showsStill = !isOffline && form == CardForm.Tile
    val state =
        rememberStill(
            control = card.main,
            every = Timing.stillRefresh,
            fetch = LocalStills.current,
            isActive = showsStill,
        )
    Crossfade(
        targetState = state.still != null && showsStill,
        animationSpec = Motion.fade(),
        modifier = modifier.testTag(TestTags.card(card.main.value)),
        label = "still",
    ) { isShown ->
        val still = state.still
        if (isShown && still != null) {
            val taken = stillTime(still)
            CameraCard(
                name = card.name,
                caption = taken,
                still = still.image,
                onTap = open,
                description = stringResource(R.string.card_camera_still, card.name, taken),
                isEditing = isEditing,
            )
        } else {
            val isMissing = state.isMissing && !isOffline
            DeviceCard(
                glyph = cardGlyph(card),
                name = card.name,
                status = if (isMissing) stringResource(R.string.card_camera_none) else status(card),
                look =
                when {
                    isOffline -> CardLook.Offline
                    isMissing -> CardLook.Warning
                    else -> CardLook.Inactive
                },
                action = CardAction.Details,
                onOpen = open,
                isEditing = isEditing,
                form = form,
            )
        }
    }
}

/** The time of day [still] was taken, as the phone shows times. */
@Composable
internal fun stillTime(still: Still): String {
    val time = Instant.ofEpochMilli(still.takenAt).atZone(ZoneId.systemDefault()).toLocalTime()
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    return Formats.timeOfDay(time, LocalConfiguration.current.locales[0], is24Hour)
}

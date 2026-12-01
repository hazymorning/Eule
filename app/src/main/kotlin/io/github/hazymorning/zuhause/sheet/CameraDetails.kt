package io.github.hazymorning.zuhause.sheet

import android.graphics.BitmapFactory
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.Timing
import io.github.hazymorning.zuhause.design.component.CameraSheet
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.LocalTime
import kotlin.time.toJavaDuration

/** A camera's sheet (components 7.8): its still, fetched at once and every `Timing.stillRefresh` while open. */
@Composable
@Suppress("InjectDispatcher") // Decoding a still is CPU work, put on Default here.
internal fun CameraDetails(card: CardUiState, still: suspend (ControlId) -> ByteArray?) {
    var shown by remember { mutableStateOf<ImageBitmap?>(null) }
    var takenAt by remember { mutableStateOf<LocalTime?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isError by remember { mutableStateOf(false) }
    LaunchedEffect(card.controls) {
        while (true) {
            isLoading = true
            val image = withContext(Dispatchers.Default) { still(card.controls.first())?.let(::decode) }
            isLoading = false
            isError = image == null
            if (image != null) {
                shown = image
                takenAt = LocalTime.now()
            }
            delay(Timing.stillRefresh)
        }
    }
    val locale = LocalConfiguration.current.locales[0]
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    CameraSheet(
        name = card.name,
        room = card.roomName,
        still = shown,
        stillTime = takenAt?.let { Formats.timeOfDay(it, locale, is24Hour) },
        isError = isError,
        isRefreshing = isLoading && takenAt?.isBefore(LocalTime.now() - Timing.stillStale.toJavaDuration()) != false,
        isUnavailable = card.state == ControlState.Unavailable,
    )
}

private fun decode(bytes: ByteArray): ImageBitmap? =
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()

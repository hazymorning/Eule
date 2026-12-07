package io.github.hazymorning.zuhause.sheet

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.ConnectionNotice
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.connectionNotice
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.sheet.Sheet
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.endingOnWords
import io.github.hazymorning.zuhause.feature.R as FeatureR
import io.github.hazymorning.zuhause.feature.collectUiState

/**
 * The offline explanation behind the connection note: why the home is out of reach and as of when the state shown is,
 * and that the app reconnects by itself. Once it is back the sheet closes.
 */
@Composable
fun ConnectionSheet(app: App, onDismiss: () -> Unit) {
    val state by app.state.collectUiState { it.connectionNotice() }
    val notice = state
    if (notice == null) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }
    val (title, message) = connectionTexts(notice)
    Sheet(title = title, onDismiss = onDismiss) { ConnectionMessage(message) }
}

/** What the connection sheet says under its title: [message], its last line, ending on its baseline. */
@Composable
internal fun ConnectionMessage(message: String) {
    Text(
        text = message,
        style = Zuhause.type.body,
        colour = Zuhause.colours.textSecondary,
        modifier = Modifier.endingOnWords(),
    )
}

/** The title and the explanation of [notice], with the time its state is from. */
@Composable
internal fun connectionTexts(notice: ConnectionNotice): Pair<String, String> {
    val locale = LocalConfiguration.current.locales[0]
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    val (title, message) = texts(notice)
    val asOf =
        when (notice) {
            is ConnectionNotice.Offline -> notice.asOf
            is ConnectionNotice.HomeOnly -> notice.asOf
            is ConnectionNotice.Unreachable -> notice.asOf
            ConnectionNotice.Starting, ConnectionNotice.Reconnecting -> null
        }
    val explanation = asOf?.let { stringResource(message, Formats.timeOfDay(it, locale, is24Hour)) }
    return stringResource(title) to (explanation ?: stringResource(message))
}

private fun texts(notice: ConnectionNotice): Pair<Int, Int> =
    when (notice) {
        ConnectionNotice.Starting -> R.string.notice_starting to R.string.offline_starting
        ConnectionNotice.Reconnecting -> R.string.connection_reconnecting to R.string.offline_reconnecting
        is ConnectionNotice.Offline -> R.string.connect_no_network to R.string.offline_no_network
        is ConnectionNotice.HomeOnly -> R.string.offline_home_only_title to R.string.offline_home_only
        is ConnectionNotice.Unreachable -> FeatureR.string.connection_unreachable to R.string.offline_unreachable
    }

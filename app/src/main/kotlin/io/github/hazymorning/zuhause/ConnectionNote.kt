package io.github.hazymorning.zuhause

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.state.StatusNote
import java.time.LocalTime

/**
 * The discreet note while the home is out of reach: the screen stays, the note says since when its state is; [onTap]
 * opens the explanation.
 */
@Composable
fun ConnectionNote(notice: ConnectionNotice, modifier: Modifier = Modifier, onTap: (() -> Unit)? = null) {
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    val locale = LocalConfiguration.current.locales[0]
    val time = { asOf: LocalTime -> Formats.timeOfDay(asOf, locale, is24Hour) }
    StatusNote(
        text =
        when (notice) {
            ConnectionNotice.Starting -> stringResource(R.string.notice_starting)
            ConnectionNotice.Reconnecting -> stringResource(R.string.notice_reconnecting)
            is ConnectionNotice.Offline -> stringResource(R.string.notice_offline, time(notice.asOf))
            is ConnectionNotice.HomeOnly -> stringResource(R.string.notice_home_only, time(notice.asOf))
            is ConnectionNotice.Unreachable -> stringResource(R.string.notice_unreachable, time(notice.asOf))
        },
        glyph = if (notice == ConnectionNotice.Starting) Glyph.Retry else Glyph.Offline,
        modifier = modifier,
        onTap = onTap,
    )
}

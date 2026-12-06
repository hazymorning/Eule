package io.github.hazymorning.zuhause.sheet

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.Timing
import io.github.hazymorning.zuhause.design.graph.GraphPoint
import io.github.hazymorning.zuhause.design.graph.LineGraph
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.Reading
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import kotlin.time.toJavaDuration

/** Fetches what a control measured since a time from Home Assistant; outside the app's screens (a render) nothing. */
val LocalHistory = staticCompositionLocalOf<suspend (ControlId, Instant) -> List<Reading>?> { { _, _ -> null } }

/**
 * What [control] measured over the last `Timing.historySpan`, as a graph under [label] with its values in [valueText]:
 * fetched when the sheet opens, and again a while after a try that brought nothing; a calm placeholder until then.
 */
@Composable
internal fun History(control: ControlId, label: String, valueText: (Double) -> String) {
    val history = LocalHistory.current
    val until = remember(control) { Instant.now() }
    val since = until - Timing.historySpan.toJavaDuration()
    var readings by remember(control) { mutableStateOf<List<Reading>?>(null) }
    var isMissing by remember(control) { mutableStateOf(false) }
    LaunchedEffect(control) {
        while (readings == null) {
            val fetched = history(control, since)
            readings = fetched
            isMissing = fetched == null
            if (fetched == null) delay(Timing.historyRetry)
        }
    }
    val locale = LocalConfiguration.current.locales[0]
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    val values = readings.orEmpty().mapNotNull { it.value }
    val empty = stringResource(if (isMissing) R.string.sheet_history_unavailable else R.string.sheet_history_none)
    // The label as quiet as a row's on a sheet, the graph's own lines in the ink under it.
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.related)) {
        Text(text = label, style = Zuhause.type.body, colour = Zuhause.colours.textSecondary)
        LineGraph(
            points = readings?.map { GraphPoint(time = it.time, value = it.value) },
            start = since.toEpochMilli(),
            end = until.toEpochMilli(),
            valueText = valueText,
            timeText = { time -> Formats.timeOfDay(localTime(time), locale, is24Hour) },
            description =
            when {
                values.isNotEmpty() -> {
                    val (lowest, highest) = valueText(values.min()) to valueText(values.max())
                    stringResource(R.string.sheet_history_range, label, lowest, highest)
                }

                readings != null || isMissing -> {
                    "$label: $empty"
                }

                else -> {
                    label
                }
            },
            empty = empty.takeIf { isMissing || readings != null },
        )
    }
}

private fun localTime(time: Long) = Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).toLocalTime()

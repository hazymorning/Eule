package io.github.hazymorning.zuhause.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R

/** "The patio door is open", "2 windows are open": what stands open, in one phrase; null when nothing does. */
@Composable
fun openText(doors: List<String>, windows: List<String>): String? {
    val count = doors.size + windows.size
    return when {
        count == 0 -> null
        count == 1 -> stringResource(R.string.briefing_open_one, (doors + windows).single())
        windows.isEmpty() -> pluralStringResource(R.plurals.briefing_open_doors, count, count)
        doors.isEmpty() -> pluralStringResource(R.plurals.briefing_open_windows, count, count)
        else -> pluralStringResource(R.plurals.briefing_open_doors_windows, count, count)
    }
}

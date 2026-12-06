package io.github.hazymorning.zuhause

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.delay

/**
 * The day today in [zone], which turns at midnight, and at once when the screen is back in front, as a phone that
 * slept counts no time on.
 */
@Composable
internal fun rememberToday(zone: ZoneId): LocalDate {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val today by produceState(initialValue = LocalDate.now(zone), lifecycle, zone) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                val now = ZonedDateTime.now(zone)
                value = now.toLocalDate()
                val midnight = now.toLocalDate().plusDays(1).atStartOfDay(zone)
                delay(Duration.between(now, midnight).toMillis().coerceAtLeast(1))
            }
        }
    }
    return today
}

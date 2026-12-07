package io.github.hazymorning.zuhause.feature.now

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import io.github.hazymorning.zuhause.design.now.NowChip
import io.github.hazymorning.zuhause.design.now.NowChipPlaceholder
import io.github.hazymorning.zuhause.feature.Host
import io.github.hazymorning.zuhause.feature.Pages
import io.github.hazymorning.zuhause.feature.collectUiState
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId

/**
 * What is going on now, at the end of Home's head ([NowChip]): the slide [Turning] picks among the entries for the
 * user and the weather now and ahead, or only the critical entries where there are any. A tap opens the list of the
 * entries, or the weather while there is none. While the home loads, its place.
 */
@Composable
internal fun NowHead(host: Host, pages: Pages) {
    val model = remember(host) { NowModel.of(host) }
    val told by model.state.collectUiState { it }
    val home by host.state.collectUiState { it.home }
    val shownHome = home
    if (shownHome == null) {
        NowChipPlaceholder()
        return
    }
    // The first time Home shows, the model may not yet have caught up with the home's weather.
    val state = if (told.weather == null && shownHome.weather != null) atRest(shownHome) else told
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val is24Hour = DateFormat.is24HourFormat(context)
    val zone = ZoneId.systemDefault()
    val words = remember(context, configuration, is24Hour) { NowWords(context.resources, zone, is24Hour) }
    val slides = remember(state, words) { headSlides(state, words, today = state.now.atZone(zone).toLocalDate()) }
    val keys = remember(state) { turnableKeys(state) }
    val turning = model.turning
    var news by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(state) {
        val picked = turning.pick(state, Instant.now())
        // News is read out as its title and what it says.
        picked.news?.let { slides[it.key] }?.let { news = listOfNotNull(it.title, it.text).joinToString(". ") }
        val wait = picked.wait ?: return@LaunchedEffect
        delay(wait.toMillis())
        turning.showPicked(Instant.now())
    }
    val slide = turning.shown?.let(slides::get) ?: keys.firstOrNull()?.let(slides::get) ?: return
    NowChip(
        slide = slide,
        slides = keys.mapNotNull(slides::get),
        count = state.entries.size,
        onTurn = { by, how -> turning.turn(by, how, Instant.now()) },
        onTap = { if (state.entries.isEmpty()) pages.weather() else pages.sheet(NowListKey) },
        step = turning.step,
        isSideways = turning.isSideways,
        isPaused = model.isListOpen,
        isIntroduced = turning.isIntroduced,
        onIntroduced = { turning.isIntroduced = true },
        news = news,
    )
}

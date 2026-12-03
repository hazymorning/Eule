package io.github.hazymorning.zuhause

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.hazymorning.zuhause.design.navigation.Tab
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * What the tabs keep while another one shows: each tab's saved state, its scroll among it, and a tap on the tab that
 * shows already, which takes its list back to the top. The tap waits for the list while a room covers Home.
 */
class TabStates(private val saved: SaveableStateHolder) {
    private val tops = Tab.entries.associateWith { Channel<Unit>(Channel.CONFLATED) }

    /** Takes [tab]'s list back to its top, now or as soon as it shows. */
    fun toTop(tab: Tab) {
        tops.getValue(tab).trySend(Unit)
    }

    /** [content] as [tab]'s screen: its state stays while another tab shows, and its list goes up with [toTop]. */
    @Composable
    fun Content(tab: Tab, content: @Composable () -> Unit) {
        saved.SaveableStateProvider(tab.name) {
            CompositionLocalProvider(LocalTopRequests provides tops.getValue(tab), content = content)
        }
    }
}

@Composable
fun rememberTabStates(): TabStates {
    val saved = rememberSaveableStateHolder()
    return remember(saved) { TabStates(saved) }
}

/** Scrolls [list] back to its top when the tab it shows is tapped again; outside a tab it does nothing. */
@Composable
fun ScrollsToTop(list: LazyListState) {
    val requests = LocalTopRequests.current ?: return
    // Received, not consumed: the channel stays open for the tab's next list when this one leaves.
    LaunchedEffect(list, requests) { requests.receiveAsFlow().collect { list.animateScrollToItem(0) } }
}

/** Scrolls [scroll], a column's, back to its top when the tab it shows is tapped again, as a list does. */
@Composable
fun ScrollsToTop(scroll: ScrollState) {
    val requests = LocalTopRequests.current ?: return
    LaunchedEffect(scroll, requests) { requests.receiveAsFlow().collect { scroll.animateScrollTo(0) } }
}

private val LocalTopRequests = staticCompositionLocalOf<ReceiveChannel<Unit>?> { null }

package io.github.hazymorning.zuhause.design.navigation

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * What the tabs keep while another one shows: each tab's saved state, such as the TV the remote shows, and a tap on the
 * tab that shows already, which takes its list back to the top. The tap waits for the list while a room covers Home.
 *
 * A tab shown after another one starts at its top, where its title stands: a page that went on where it was left
 * reads as a page found in the middle, not as the tab chosen. A tab shown again after a page it opened, such as a room
 * or the licences, goes on where it was, as the way back should.
 */
public class TabStates(private val saved: SaveableStateHolder) {
    private val tops = Tab.entries.associateWith { Channel<Unit>(Channel.CONFLATED) }

    // The tab shown last, whatever was opened from it since.
    private var last: Tab? = null

    /** Takes [tab]'s list back to its top, now or as soon as it shows. */
    public fun toTop(tab: Tab) {
        tops.getValue(tab).trySend(Unit)
    }

    /** [content] as [tab]'s screen: its state stays while another tab shows, and its list goes up with [toTop]. */
    @Composable
    public fun Content(tab: Tab, content: @Composable () -> Unit) {
        val isAnew = remember { last != null && last != tab }
        DisposableEffect(tab) {
            last = tab
            onDispose {}
        }
        saved.SaveableStateProvider(tab.name) {
            CompositionLocalProvider(
                LocalTopRequests provides tops.getValue(tab),
                LocalStartsAtTop provides isAnew,
                content = content,
            )
        }
    }
}

@Composable
public fun rememberTabStates(): TabStates {
    val saved = rememberSaveableStateHolder()
    return remember(saved) { TabStates(saved) }
}

/**
 * Scrolls [list] back to its top when the tab it shows is tapped again, and puts it there before it shows where a tab
 * is shown after another one ([TabStates]); outside a tab it does nothing.
 */
@Composable
internal fun ScrollsToTop(list: LazyListState) {
    if (LocalStartsAtTop.current) {
        DisposableEffect(list) {
            list.requestScrollToItem(0)
            onDispose {}
        }
    }
    val requests = LocalTopRequests.current ?: return
    // Received, not consumed: the channel stays open for the tab's next list when this one leaves.
    LaunchedEffect(list, requests) { requests.receiveAsFlow().collect { list.animateScrollToItem(0) } }
}

private val LocalTopRequests = staticCompositionLocalOf<ReceiveChannel<Unit>?> { null }

// Whether the tab around starts at its top, as it shows after another one.
private val LocalStartsAtTop = staticCompositionLocalOf { false }

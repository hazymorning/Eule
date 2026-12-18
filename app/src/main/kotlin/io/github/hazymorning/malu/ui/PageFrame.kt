package io.github.hazymorning.malu.ui

import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import io.github.hazymorning.malu.AppGraph
import io.github.hazymorning.malu.web.PageHost

/** A page host for as long as the caller stays; a new one replaces it when its renderer goes. Null without a WebView. */
@Composable
fun rememberPageHost(graph: AppGraph, listener: PageHost.Listener): PageHost? {
    val context = LocalContext.current
    var generation by remember { mutableIntStateOf(0) }
    val host = remember(generation) {
        PageHost.create(
            context,
            graph,
            object : PageHost.Listener by listener {
                override fun onGone() {
                    listener.onGone()
                    generation += 1
                }
            },
        )
    }
    DisposableEffect(host) {
        onDispose { host?.destroy() }
    }
    return host
}

/** Shows the page of [host]; [update] reaches the frame around it. */
@Composable
fun PageFrame(host: PageHost, modifier: Modifier = Modifier, update: (View) -> Unit = {}) {
    key(host) {
        AndroidView(
            factory = { context ->
                FrameLayout(context).apply {
                    val page = host.webView
                    (page.parent as? ViewGroup)?.removeView(page)
                    addView(page, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                }
            },
            modifier = modifier,
            update = update,
        )
    }
}

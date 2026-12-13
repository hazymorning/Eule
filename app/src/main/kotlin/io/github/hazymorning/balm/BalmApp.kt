package io.github.hazymorning.balm

import android.app.Application
import android.content.Context
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewOutcomeReceiver
import androidx.webkit.WebViewStartUpConfig
import androidx.webkit.WebViewStartUpResult
import androidx.webkit.WebViewStartupException
import io.github.hazymorning.balm.data.LegacyData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor

class BalmApp : Application() {
    lateinit var graph: AppGraph
        private set

    override fun onCreate() {
        super.onCreate()
        // Before anything reads a file or starts a WebView.
        LegacyData.removeOnce(this)
        graph = AppGraph(this).also { it.load() }
        // Signed in, the dashboard opens next: its WebView starts in the background while the screen is set up.
        if (graph.signedIn.value) {
            WebViewCompat.startUpWebView(
                this,
                WebViewStartUpConfig.Builder(Dispatchers.IO.asExecutor()).build(),
                object : WebViewOutcomeReceiver<WebViewStartUpResult, WebViewStartupException> {
                    override fun onResult(result: WebViewStartUpResult) = Unit

                    // Without a usable WebView the dashboard says so itself.
                    override fun onError(error: WebViewStartupException) = Unit
                },
            )
        }
    }
}

val Context.graph: AppGraph get() = (applicationContext as BalmApp).graph

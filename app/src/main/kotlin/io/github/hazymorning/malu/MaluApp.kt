package io.github.hazymorning.malu

import android.app.Application
import android.content.Context
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewOutcomeReceiver
import androidx.webkit.WebViewStartUpConfig
import androidx.webkit.WebViewStartUpResult
import androidx.webkit.WebViewStartupException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor

class MaluApp : Application() {
    lateinit var graph: AppGraph
        private set

    override fun onCreate() {
        super.onCreate()
        Migration.run(this)
        graph = AppGraph(this).also { it.load() }
        if (graph.signedIn.value) {
            WebViewCompat.startUpWebView(
                this,
                WebViewStartUpConfig.Builder(Dispatchers.IO.asExecutor()).build(),
                object : WebViewOutcomeReceiver<WebViewStartUpResult, WebViewStartupException> {
                    override fun onResult(result: WebViewStartUpResult) = Unit

                    override fun onError(error: WebViewStartupException) = Unit
                },
            )
        }
    }
}

val Context.graph: AppGraph get() = (applicationContext as MaluApp).graph

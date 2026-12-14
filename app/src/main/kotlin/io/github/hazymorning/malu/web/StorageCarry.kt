package io.github.hazymorning.malu.web

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.net.toUri
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import io.github.hazymorning.malu.ha.HaJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.io.ByteArrayInputStream
import kotlin.coroutines.resume

/**
 * Reads what pages kept in their storage under an address the dashboard had before, so that favourites and the like
 * stay when the address changes. A WebView of its own loads an empty page there that hands the storage over.
 */
@SuppressLint("SetJavaScriptEnabled", "RequiresFeature")
object StorageCarry {
    private const val BRIDGE = "carry"
    private const val PAGE = "<!doctype html><script>" +
        "$BRIDGE.postMessage(JSON.stringify(Object.fromEntries(Object.keys(localStorage).map((k) => [k, localStorage.getItem(k)]))))" +
        "</script>"
    // A WebView answers in well under a second; one that does not leaves the storage for the next start.
    private const val WAIT = 5_000L

    /** The storage of [origin], or null where it could not be read. */
    suspend fun read(context: Context, origin: String): Map<String, String>? = withContext(Dispatchers.Main) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) return@withContext null
        val webView = try {
            WebView(context)
        } catch (e: Exception) {
            return@withContext null
        }
        try {
            withTimeoutOrNull(WAIT) {
                suspendCancellableCoroutine { done ->
                    with(webView.settings) {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        allowFileAccess = false
                        allowContentAccess = false
                    }
                    val host = origin.toUri().host
                    webView.webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse {
                            val page = request.url.host == host && request.isForMainFrame
                            return WebResourceResponse(
                                "text/html", "utf-8", if (page) 200 else 404, if (page) "OK" else "Not Found",
                                mapOf("Cache-Control" to "no-store"),
                                ByteArrayInputStream(if (page) PAGE.encodeToByteArray() else ByteArray(0)),
                            )
                        }

                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = true

                        // The next start tries again.
                        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                            if (done.isActive) done.resume(null)
                            return true
                        }
                    }
                    WebViewCompat.addWebMessageListener(webView, BRIDGE, setOf(origin)) { _, message, _, isMainFrame, _ ->
                        if (isMainFrame && done.isActive) done.resume(parse(message.data))
                    }
                    webView.loadUrl("$origin/")
                }
            }
        } finally {
            webView.destroy()
        }
    }

    private fun parse(data: String?): Map<String, String>? {
        val stored = runCatching { HaJson.parseToJsonElement(data ?: return null) as? JsonObject }.getOrNull() ?: return null
        return stored.mapNotNull { (key, value) -> (value as? JsonPrimitive)?.takeIf { it.isString }?.let { key to it.content } }.toMap()
    }
}

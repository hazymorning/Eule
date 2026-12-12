package io.github.hazymorning.balm.web

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.HapticFeedbackConstants
import android.view.View
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.net.toUri
import androidx.webkit.JavaScriptReplyProxy
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import io.github.hazymorning.balm.AppGraph
import io.github.hazymorning.balm.R
import io.github.hazymorning.balm.data.DashboardLook
import io.github.hazymorning.balm.ha.EntitySnapshot
import io.github.hazymorning.balm.ha.EntityIdPattern
import io.github.hazymorning.balm.ha.EntityState
import io.github.hazymorning.balm.ha.HaError
import io.github.hazymorning.balm.ha.HaJson
import io.github.hazymorning.balm.ha.HomeReads
import io.github.hazymorning.balm.ha.NotConnectedException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import okhttp3.Request
import java.io.ByteArrayInputStream
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.roundToInt

/** Something a page reported: a refused tap, a failed action or a script error. */
data class PageProblem(
    val code: String,
    val detail: String,
    /** What went wrong in words from elsewhere: Home Assistant's answer or the text of a script error. */
    val message: String = "",
    val source: String? = null,
    val line: Int = 0,
)

/**
 * A WebView that shows a [Page]. The page comes from memory under its own origin; every other path is fetched from
 * Home Assistant without credentials. Pages talk to the app only through a message channel that offers reading
 * states and calling actions: the login never reaches them.
 */
// Only create() builds one, and it checks for WEB_MESSAGE_LISTENER first.
@SuppressLint("SetJavaScriptEnabled", "RequiresFeature")
class PageHost private constructor(
    val webView: WebView,
    private val graph: AppGraph,
    private val scope: CoroutineScope,
    private val listener: Listener,
) {
    interface Listener {
        fun onReady(background: Int?) {}
        fun onProblem(problem: PageProblem) {}
        /** The renderer died; this host is unusable and must be replaced. */
        fun onGone() {}
        /** While the page is edited, a module was tapped. */
        fun onModule(id: String) {}
        /** A popup opened on the page, or the last one closed. */
        fun onPopups(open: Boolean) {}
        /** The page went to a view of its own, such as #lighting, or came back to its start. */
        fun onView(away: Boolean) {}
        /** While the page is edited, a card was lifted ("start"), moved over or off the bin ("over"), or put down ("end"). */
        fun onDrag(phase: String, bin: Boolean) {}
        /** While the page is edited, its modules were moved into this order. */
        fun onOrder(ids: List<String>) {}
        /** While the page is edited, a module was dropped on the bin. */
        fun onRemove(id: String) {}
        /** The page's own element for the settings (balm-settings) was tapped. */
        fun onSettings() {}
        /** Whether the page has an element of its own for the settings, so that the app needs no button for them. */
        fun onOwnSettings(own: Boolean) {}
        /** The look the page declares in its light or [dark] design for the app's screens above it, or none (null). */
        fun onLook(look: DashboardLook?, dark: Boolean) {}
    }

    @Volatile private var page: Page? = null
    /** The page the WebView received last; a document starts out with its states. */
    @Volatile private var served: Page? = null
    private val key = "page-${counter.incrementAndGet()}"
    /** Until the page that is loading names what it uses, the last page's entities stay followed. */
    @Volatile private var fresh = false
    /** Counts the loads, so that a page being replaced cannot answer for the one that replaces it. */
    @Volatile private var generation = 0
    private var reply: JavaScriptReplyProxy? = null
    private var shown: Map<String, EntityState> = emptyMap()
    private var shownMissing: Set<String> = emptySet()
    private var insets = Insets()
    private var editing = false
    /** The order the page moved its modules into, until the library follows. */
    @Volatile private var arranged: List<String>? = null
    private var selected: String? = null
    /** Where the page was scrolled before it was replaced, in CSS pixels; the new page starts there. */
    private var scrollTo = 0
    private val context: Context get() = webView.context

    init {
        configure()
        scope.launch { graph.entities.snapshot.collect(::push) }
    }

    /** Shows [next]; the WebView reloads only when the content differs from what it shows. */
    fun show(next: Page) {
        val current = page
        page = next
        val moved = arranged
        arranged = null
        if (current != null && current.fingerprint == next.fingerprint) return
        // Cards moved by a finger already stand where the rebuilt page would put them.
        if (current != null && moved != null && next.modules == moved && next.content == current.content) return
        load(next)
    }

    fun setInsets(next: Insets) {
        if (next == insets) return
        insets = next
        if (reply != null) applyInsets()
    }

    /** Frames the modules, one of them [selected]; a tap on a frame names its module instead of reaching the page. */
    fun setEditing(on: Boolean, selected: String? = null) {
        if (on == editing && selected == this.selected) return
        editing = on
        this.selected = selected
        if (reply != null) applyEditing()
    }

    /** Closes the page's popups, as the back key does on a phone. */
    fun closePopups() {
        reply?.postMessage(buildJsonObject { put("t", "close") }.toString())
    }

    private fun applyEditing() {
        val message = buildJsonObject {
            put("t", "editing")
            put("on", editing)
            selected?.let { put("selected", it) }
        }
        reply?.postMessage(message.toString())
    }

    private fun applyInsets() {
        val css = HaJson.encodeToString(JsonPrimitive.serializer(), JsonPrimitive(PageBuilder.insetsCss(insets)))
        webView.evaluateJavascript("(()=>{const s=document.getElementById('balm-insets');if(s)s.textContent=$css})()", null)
    }

    fun destroy() {
        reply = null
        graph.following.pageUses(key, emptySet(), replace = true)
        webView.stopLoading()
        (webView.parent as? android.view.ViewGroup)?.removeView(webView)
        webView.destroy()
    }

    private fun load(next: Page) {
        generation++
        if (reply != null) scrollTo = (webView.scrollY / context.resources.displayMetrics.density).roundToInt()
        reply = null
        // The same dashboard, rebuilt, opens in the view it showed.
        val view = webView.url?.substringAfter('#', "").orEmpty()
        webView.loadUrl("${PageBuilder.ORIGIN}/" + if (view.isEmpty()) "" else "#$view")
    }

    /** Back to the page's start from a view of its own, as the back key does on a phone. */
    fun back() {
        reply?.postMessage(buildJsonObject { put("t", "back") }.toString())
    }

    private fun configure() {
        with(webView.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            textZoom = (context.resources.configuration.fontScale * 100).roundToInt()
            setSupportZoom(false)
            offscreenPreRaster = true
        }
        if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
            WebSettingsCompat.setAlgorithmicDarkeningAllowed(webView.settings, false)
        }
        webView.setBackgroundColor(Color.TRANSPARENT)
        // Covered by another screen, the page still loads and answers: the system must not freeze its renderer then.
        webView.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
        webView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        webView.webChromeClient = WebChromeClient()
        webView.webViewClient = Client()
        WebViewCompat.addWebMessageListener(webView, BRIDGE, setOf(PageBuilder.ORIGIN)) { _, message, _, isMainFrame, replyProxy ->
            val data = message.data
            if (isMainFrame && data != null) receive(data, replyProxy)
        }
    }

    private fun receive(data: String, replyProxy: JavaScriptReplyProxy) {
        val message = runCatching { HaJson.parseToJsonElement(data) as? JsonObject }.getOrNull() ?: return
        if ((message["load"] as? JsonPrimitive)?.intOrNull != generation) return
        when (message.text("t")) {
            "ready" -> {
                reply = replyProxy
                // A reload starts again from the states the page was served with, not from what was sent since.
                served?.let {
                    shown = it.states
                    shownMissing = it.missing
                }
                // The page was built with the insets of its time; they may have changed while it loaded.
                applyInsets()
                // The same dashboard, rebuilt, stays where it was; then a chosen module comes into view.
                if (scrollTo > 0) replyProxy.postMessage(buildJsonObject { put("t", "scroll"); put("top", scrollTo) }.toString())
                scrollTo = 0
                if (editing) applyEditing()
                if (fresh) graph.following.pageUses(key, emptySet(), replace = true)
                fresh = false
                push(graph.entities.snapshot.value)
                listener.onOwnSettings((message["settings"] as? JsonPrimitive)?.booleanOrNull == true)
                listener.onReady(parseCssColor(message.text("background")))
                listener.onView((message["away"] as? JsonPrimitive)?.booleanOrNull == true)
            }
            "need" -> {
                val ids = (message["ids"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
                graph.following.pageUses(key, ids.toSet(), replace = fresh)
                fresh = false
            }
            "call" -> call(message, replyProxy)
            "read" -> read(message, replyProxy)
            "settings" -> when {
                (message["open"] as? JsonPrimitive)?.booleanOrNull == true -> listener.onSettings()
                message["own"] is JsonPrimitive -> listener.onOwnSettings((message["own"] as JsonPrimitive).booleanOrNull == true)
            }
            "problem" -> listener.onProblem(
                PageProblem(message.text("code") ?: "failed", message.text("detail").orEmpty(), message.text("message").orEmpty()),
            )
            "error" -> listener.onProblem(
                PageProblem(
                    code = "script",
                    detail = message.text("message").orEmpty(),
                    source = message.text("source"),
                    line = (message["line"] as? JsonPrimitive)?.intOrNull ?: 0,
                ),
            )
            "tap" -> webView.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            "module" -> message.text("id")?.let(listener::onModule)
            "popups" -> listener.onPopups((message["open"] as? JsonPrimitive)?.booleanOrNull == true)
            "look" -> listener.onLook(readLook(message), (message["dark"] as? JsonPrimitive)?.booleanOrNull == true)
            "view" -> listener.onView((message["away"] as? JsonPrimitive)?.booleanOrNull == true)
            "drag" -> listener.onDrag(message.text("phase").orEmpty(), (message["bin"] as? JsonPrimitive)?.booleanOrNull == true)
            "order" -> {
                val ids = (message["ids"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
                arranged = ids
                listener.onOrder(ids)
            }
            "remove" -> message.text("id")?.let(listener::onRemove)
        }
    }

    private fun push(snapshot: EntitySnapshot) {
        val proxy = reply ?: return
        val changed = snapshot.entities.filter { (id, entity) -> shown[id] != entity }
        val removed = shown.keys - snapshot.entities.keys
        val missingChanged = snapshot.missing != shownMissing
        if (changed.isEmpty() && removed.isEmpty() && !missingChanged) return
        val message = buildJsonObject {
            put("t", "states")
            put("changed", JsonObject(changed.mapValues { HaJson.encodeToJsonElement(EntityState.serializer(), it.value) }))
            put("removed", JsonArray(removed.map(::JsonPrimitive)))
            if (missingChanged) put("missing", JsonArray(snapshot.missing.map(::JsonPrimitive)))
        }
        proxy.postMessage(message.toString())
        shown = snapshot.entities
        shownMissing = snapshot.missing
    }

    private fun call(message: JsonObject, proxy: JavaScriptReplyProxy) {
        val id = (message["id"] as? JsonPrimitive)?.intOrNull ?: return
        val action = message.text("action").orEmpty()
        var data = message["data"] as? JsonObject ?: JsonObject(emptyMap())
        var target = message["target"] as? JsonObject
        if (target == null && data["target"] is JsonObject) {
            target = data["target"] as JsonObject
            data = JsonObject(data - "target")
        }
        scope.launch {
            val answer = try {
                val parts = action.split('.')
                if (parts.size != 2) throw HaError("invalid_format", action)
                val result = callAction(parts[0], parts[1], data, target)
                buildJsonObject {
                    put("t", "result")
                    put("id", id)
                    put("ok", true)
                    put("response", (result as? JsonObject)?.get("response") ?: JsonNull)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                buildJsonObject {
                    put("t", "result")
                    put("id", id)
                    put("ok", false)
                    put("error", describe(e))
                }
            }
            proxy.postMessage(answer.toString())
        }
    }

    /** Answers a page that reads what the states do not hold: the areas, a past or a scene's settings ([HomeReads]). */
    private fun read(message: JsonObject, proxy: JavaScriptReplyProxy) {
        val id = (message["id"] as? JsonPrimitive)?.intOrNull ?: return
        scope.launch {
            val answer = try {
                val result = when (val what = message.text("what")) {
                    "areas" -> HomeReads.areas(graph.connection)
                    "history" -> {
                        val ids = (message["ids"] as? JsonArray).orEmpty()
                            .mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
                            .filter(EntityIdPattern::matches)
                        val hours = (message["hours"] as? JsonPrimitive)?.doubleOrNull?.roundToInt() ?: DEFAULT_HOURS
                        if (ids.isEmpty()) JsonObject(emptyMap()) else HomeReads.history(graph.connection, ids, hours)
                    }
                    "scene" -> {
                        val scene = message.text("scene")?.takeIf { it.startsWith("scene.") && EntityIdPattern.matches(it) }
                        scene?.let { sceneConfigId(it) }?.let { graph.sceneSettings(it) }
                    }
                    else -> throw HaError("unknown_read", what.orEmpty())
                }
                buildJsonObject {
                    put("t", "result")
                    put("id", id)
                    put("ok", true)
                    put("response", result ?: JsonNull)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                buildJsonObject {
                    put("t", "result")
                    put("id", id)
                    put("ok", false)
                    put("error", describe(e))
                }
            }
            // A long past makes a long text; it is written away from the main thread.
            val text = withContext(Dispatchers.Default) { answer.toString() }
            proxy.postMessage(text)
        }
    }

    /**
     * The ID that a scene has in Home Assistant's editor, from its state. A scene the app does not follow yet, such as
     * one a script names only as it runs, is followed first; null where Home Assistant does not know the scene.
     */
    private suspend fun sceneConfigId(scene: String): String? {
        graph.entities.snapshot.value.entities[scene]?.let { return it.attribute("id") }
        graph.following.pageUses(key, setOf(scene), replace = false)
        val snapshot = withTimeoutOrNull(SCENE_WAIT) {
            graph.entities.snapshot.first { scene in it.entities || scene in it.missing }
        } ?: throw NotConnectedException()
        return snapshot.entities[scene]?.attribute("id")
    }

    /** Asks for the response of actions that give one, so that scripts receive it. */
    private suspend fun callAction(domain: String, service: String, data: JsonObject, target: JsonObject?): JsonElement? {
        val responds = graph.catalog.catalog.value?.action("$domain.$service")?.responds == true
        return graph.connection.callService(domain, service, data, target, responds)
    }

    private fun describe(e: Exception): String = when (e) {
        is HaError -> e.message ?: e.code
        is NotConnectedException -> context.getString(R.string.problem_not_connected)
        else -> context.getString(R.string.problem_no_answer)
    }

    private inner class Client : WebViewClient() {
        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
            val url = request.url
            if (url.host != PageBuilder.HOST) return null
            val path = url.path.orEmpty()
            val current = page
            return when {
                request.method != "GET" -> status(405, "Method Not Allowed")
                path == "/" -> current?.let { serve(it, request.isForMainFrame) } ?: status(404, "Not Found")
                path == "/_balm/runtime.js" -> asset("web/runtime.js", "text/javascript")
                path == "/_balm/base.css" -> asset("web/base.css", "text/css")
                path.startsWith(PageBuilder.FONT_PATH) -> font(path.removePrefix(PageBuilder.FONT_PATH).substringBefore('.'))
                path.startsWith(PageBuilder.SCRIPT_PATH) ->
                    current?.scripts?.get(path.removePrefix(PageBuilder.SCRIPT_PATH).removeSuffix(".js"))
                        ?.let { text("text/javascript", it) } ?: status(404, "Not Found")
                path.startsWith("/_balm/") -> status(404, "Not Found")
                else -> forward(request)
            }
        }

        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            val url = request.url
            if (!request.isForMainFrame) return false
            if (url.host == PageBuilder.HOST && url.path.orEmpty().let { it.isEmpty() || it == "/" }) return false
            val outside = when {
                url.host == PageBuilder.HOST -> {
                    val base = graph.baseUrl() ?: return true
                    val resolved = base.resolve(url.encodedPath.orEmpty() + (url.encodedQuery?.let { "?$it" } ?: ""))
                    (resolved?.toString() ?: return true).toUri()
                }
                url.scheme in EXTERNAL_SCHEMES -> url
                else -> return true
            }
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, outside).addCategory(Intent.CATEGORY_BROWSABLE))
            } catch (e: ActivityNotFoundException) {
                listener.onProblem(PageProblem("link", outside.toString()))
            }
            return true
        }

        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
            reply = null
            listener.onGone()
            return true
        }
    }

    private fun forward(request: WebResourceRequest): WebResourceResponse {
        val base = graph.baseUrl() ?: return status(404, "Not Found")
        val url = request.url
        val target = base.newBuilder()
            .encodedPath(url.encodedPath?.takeIf { it.startsWith("/") } ?: "/")
            .encodedQuery(url.encodedQuery)
            .build()
        val builder = Request.Builder().url(target)
        for (name in FORWARDED_REQUEST_HEADERS) {
            request.requestHeaders.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }
                ?.let { builder.header(name, it.value) }
        }
        return try {
            val response = graph.proxyHttp.newCall(builder.build()).execute()
            val code = if (response.code in 300..399) 502 else response.code
            val type = response.body.contentType()
            val headers = response.headers.names()
                .filter { it.lowercase() in FORWARDED_RESPONSE_HEADERS }
                .associateWith { response.headers.values(it).joinToString(", ") }
            WebResourceResponse(
                type?.let { "${it.type}/${it.subtype}" } ?: "application/octet-stream",
                type?.charset()?.name(),
                code,
                response.message.ifBlank { if (code in 200..299) "OK" else "Error" },
                headers,
                response.body.byteStream(),
            )
        } catch (e: IOException) {
            status(502, "Bad Gateway")
        }
    }

    /** The page for a document the WebView loads, also after a reload or a link within the page. */
    private fun serve(current: Page, mainFrame: Boolean): WebResourceResponse {
        if (mainFrame) {
            served = current
            fresh = true
        }
        return text("text/html", PageBuilder.forLoad(current.html, generation))
    }

    /** A font from the phone; it never changes under its ID, so the page may keep it. */
    private fun font(id: String): WebResourceResponse {
        val face = graph.fonts.fonts.value.firstOrNull { it.id == id } ?: return status(404, "Not Found")
        val file = graph.fonts.file(face)
        if (!file.exists()) return status(404, "Not Found")
        return WebResourceResponse("font/${face.format}", null, 200, "OK", mapOf("Cache-Control" to "max-age=31536000, immutable"), file.inputStream())
    }

    private fun text(type: String, content: String) = WebResourceResponse(
        type, "utf-8", 200, "OK", NO_STORE, ByteArrayInputStream(content.encodeToByteArray()),
    )

    private fun asset(path: String, type: String) = WebResourceResponse(
        type, "utf-8", 200, "OK", NO_STORE, context.assets.open(path),
    )

    private fun status(code: Int, reason: String) = WebResourceResponse(
        "text/plain", "utf-8", code, reason, NO_STORE, ByteArrayInputStream(ByteArray(0)),
    )

    companion object {
        private const val BRIDGE = "balmNative"
        /** The past a page reads when it names no span, in hours. */
        private const val DEFAULT_HOURS = 24
        /** How long a page's question about a scene waits for the app to follow it, in milliseconds. */
        private const val SCENE_WAIT = 10_000L
        private val counter = AtomicInteger()
        private val NO_STORE = mapOf("Cache-Control" to "no-store")
        private val EXTERNAL_SCHEMES = setOf("http", "https", "mailto", "tel", "sms", "geo", "intent")
        private val FORWARDED_REQUEST_HEADERS = listOf("Accept", "Range", "If-None-Match", "If-Modified-Since")
        private val FORWARDED_RESPONSE_HEADERS =
            setOf("cache-control", "content-range", "accept-ranges", "etag", "last-modified", "expires")

        /** Whether this device's WebView can host pages; false means it is missing or too old. */
        fun supported(): Boolean = try {
            WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)
        } catch (e: Exception) {
            false
        }

        /** A new host, or null when this device has no usable WebView. */
        fun create(context: Context, graph: AppGraph, scope: CoroutineScope, listener: Listener): PageHost? {
            if (!supported()) return null
            val webView = try {
                WebView(context)
            } catch (e: Exception) {
                return null
            }
            return PageHost(webView, graph, scope, listener)
        }

        /** Reads `rgb(…)` and `rgba(…)` as the page reports its colors, as ARGB; transparent counts as none. */
        fun parseCssColor(value: String?): Int? {
            val numbers = Regex("""[\d.]+""").findAll(value ?: return null).mapNotNull { it.value.toFloatOrNull() }.toList()
            if (numbers.size < 3) return null
            val alpha = numbers.getOrNull(3) ?: 1f
            if (alpha < 0.99f) return null
            val (red, green, blue) = numbers.take(3).map { it.roundToInt().coerceIn(0, 255) }
            return (0xFF shl 24) or (red shl 16) or (green shl 8) or blue
        }

        /**
         * The look a page reported ({t: "look", dark, look}): what it declares on its :root for the app's screens
         * above the dashboard. Null where it declares nothing the app can use.
         */
        fun readLook(message: JsonObject): DashboardLook? {
            val look = message["look"] as? JsonObject ?: return null
            fun color(key: String) = parseCssColor((look[key] as? JsonPrimitive)?.contentOrNull)
            val read = DashboardLook(
                page = color("page"),
                surface = color("surface"),
                raised = color("raised"),
                ink = color("ink"),
                inkMuted = color("inkMuted"),
                radius = (look["radius"] as? JsonPrimitive)?.floatOrNull?.takeIf { it.isFinite() && it >= 0f },
                dark = (message["dark"] as? JsonPrimitive)?.booleanOrNull == true,
            )
            return read.takeIf { it.colored || it.radius != null }
        }
    }
}

private fun JsonObject.text(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull

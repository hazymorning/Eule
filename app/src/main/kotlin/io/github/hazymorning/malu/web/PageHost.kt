package io.github.hazymorning.malu.web

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.net.Uri
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.webkit.JavaScriptReplyProxy
import androidx.webkit.Profile
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import io.github.hazymorning.malu.AppGraph
import io.github.hazymorning.malu.R
import io.github.hazymorning.malu.data.DashboardLook
import io.github.hazymorning.malu.ha.EntityIdPattern
import io.github.hazymorning.malu.ha.EntitySnapshot
import io.github.hazymorning.malu.ha.EntityState
import io.github.hazymorning.malu.ha.HaError
import io.github.hazymorning.malu.ha.HaJson
import io.github.hazymorning.malu.ha.HomeReads
import io.github.hazymorning.malu.ha.NotConnectedException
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
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import java.io.ByteArrayInputStream
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.roundToInt

/** Something a page reported: a refused tap, a failed action or a script error. */
data class PageProblem(
    val code: String,
    val detail: String,
    /** Error text from elsewhere, such as Home Assistant's answer, shown as it is. */
    val message: String = "",
    val source: String? = null,
    val line: Int = 0,
)

/**
 * A WebView that shows a [Page] from memory under its own origin; every other path is fetched from Home Assistant
 * without credentials. Pages reach the app only through a message channel, so the login never reaches them.
 */
// create() checks for WEB_MESSAGE_LISTENER before it builds one.
@SuppressLint("SetJavaScriptEnabled", "RequiresFeature")
class PageHost private constructor(
    val webView: WebView,
    private val graph: AppGraph,
    private val scope: CoroutineScope,
    private val listener: Listener,
) {
    interface Listener {
        /**
         * Whether the app's window is still to show its first frame: the page loaded then is what the system's start
         * screen uncovers, so it appears whole and at once. Asked from the thread that serves the page.
         */
        fun opening(): Boolean = false
        /** The page has appeared, on a [background] of this color; the WebView may still be drawing it. */
        fun onReady(background: Int?) {}
        /** The WebView can draw the page that appeared: a frame drawn from now on shows it. */
        fun onDrawn() {}
        fun onProblem(problem: PageProblem) {}
        /** The renderer died; this host is unusable and must be replaced. */
        fun onGone() {}
        /** A module was tapped while editing; [leads] names the page's views its links open, for [openLead]. */
        fun onModule(id: String, leads: List<String>) {}
        /** A popup opened, or the last one closed. */
        fun onPopups(open: Boolean) {}
        /** The page went to a view of its own, such as #lighting, or back to its start. */
        fun onView(away: Boolean) {}
        /** While editing, a card was lifted ("start"), moved over or off the bin ("over"), or put down ("end"). */
        fun onDrag(phase: String, bin: Boolean) {}
        fun onOrder(ids: List<String>) {}
        /** While editing, a module was dropped on the bin. */
        fun onRemove(id: String) {}
        /** The page's own settings element (malu-settings) was tapped. */
        fun onSettings() {}
        /** Whether the page has its own settings element, so that the app needs no button for them. */
        fun onOwnSettings(own: Boolean) {}
        /** The look the page declares for the app's screens in its light or [dark] design, or null for none. */
        fun onLook(look: DashboardLook?, dark: Boolean) {}
    }

    @Volatile private var page: Page? = null
    /** The page the WebView received last; a new document starts out with its states. */
    @Volatile private var served: Page? = null
    private val key = "page-${counter.incrementAndGet()}"
    /** Until a newly served page names what it uses, the previous page's entities stay followed. */
    @Volatile private var fresh = false
    /** Counts the loads, so that a page being replaced cannot answer for the one that replaces it. */
    @Volatile private var generation = 0
    private var reply: JavaScriptReplyProxy? = null
    /** The WebView is gone; messages its page sent before still arrive and are dropped. */
    private var destroyed = false
    private var shown: Map<String, EntityState> = emptyMap()
    private var shownMissing: Set<String> = emptySet()
    private var insets = Insets()
    private var editing = false
    /** The order the page moved its modules into, until the library follows. */
    @Volatile private var arranged: List<String>? = null
    private var selected: String? = null
    /** The scroll position of the replaced page in CSS pixels, where the new one starts. */
    private var scrollTo = 0
    /** The last touch, key press or click through an accessibility service on the page, in [SystemClock.uptimeMillis]. */
    private var lastInput = 0L
    private val context: Context get() = webView.context

    init {
        configure()
        scope.launch { graph.entities.snapshot.collect(::pushAside) }
    }

    /** Shows [next]; the WebView reloads only when the content differs from what it shows. */
    fun show(next: Page) {
        val current = page
        page = next
        val moved = arranged
        arranged = null
        if (current != null && current.fingerprint == next.fingerprint) return
        // After a drag the page already shows its modules in the new order.
        if (current != null && moved != null && next.modules == moved && next.content == current.content) return
        load()
    }

    fun setInsets(next: Insets) {
        if (next == insets) return
        insets = next
        if (reply != null) applyInsets()
    }

    /** Frames the modules, one of them [selected]; a tap on a frame selects its module instead of reaching the page. */
    fun setEditing(on: Boolean, selected: String?) {
        if (on == editing && selected == this.selected) return
        editing = on
        this.selected = selected
        if (reply != null) applyEditing()
    }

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
        webView.evaluateJavascript("(()=>{const s=document.getElementById('malu-insets');if(s)s.textContent=$css})()", null)
    }

    fun destroy() {
        destroyed = true
        reply = null
        graph.following.pageUses(key, emptySet(), replace = true)
        webView.stopLoading()
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.destroy()
    }

    private fun load() {
        generation++
        if (reply != null) scrollTo = (webView.scrollY / context.resources.displayMetrics.density).roundToInt()
        reply = null
        // A rebuilt dashboard opens in the view it showed.
        val address = rebuiltAddress(webView.url)
        if (address != null) webView.loadUrl(address) else webView.reload()
    }

    /** Leaves a view of the page for its start, as the back key does. */
    fun back() {
        reply?.postMessage(buildJsonObject { put("t", "back") }.toString())
    }

    /** While editing, opens the [index]th lead that onModule named for module [id]. */
    fun openLead(id: String, index: Int) {
        val message = buildJsonObject {
            put("t", "lead")
            put("id", id)
            put("index", index)
        }
        reply?.postMessage(message.toString())
    }

    // The touch and key listeners only note the time; the WebView still handles every event.
    @SuppressLint("ClickableViewAccessibility")
    private fun configure() {
        with(webView.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            textZoom = (context.resources.configuration.fontScale * 100).roundToInt()
            setSupportZoom(false)
            setGeolocationEnabled(false)
            offscreenPreRaster = true
        }
        if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
            WebSettingsCompat.setAlgorithmicDarkeningAllowed(webView.settings, false)
        }
        webView.setBackgroundColor(Color.TRANSPARENT)
        // Covered by another screen, the page still loads and answers, so its renderer must not be frozen.
        webView.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
        webView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        webView.setOnTouchListener { _, _ ->
            lastInput = SystemClock.uptimeMillis()
            false
        }
        (webView as? PageView)?.onUserInput = { lastInput = SystemClock.uptimeMillis() }
        // What a page writes to its console may name the home's states: outside a debug build it stays out of the log.
        val debuggable = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        webView.webChromeClient = object : WebChromeClient() {
            override fun onConsoleMessage(message: ConsoleMessage): Boolean = !debuggable
        }
        webView.webViewClient = Client()
        WebViewCompat.addWebMessageListener(webView, BRIDGE, setOf(PageBuilder.ORIGIN)) { _, message, _, isMainFrame, replyProxy ->
            val data = message.data
            if (isMainFrame && data != null) receive(data, replyProxy)
        }
    }

    private fun receive(data: String, replyProxy: JavaScriptReplyProxy) {
        if (destroyed || data.length > MOST_MESSAGE) return
        val message = runCatching { HaJson.parseToJsonElement(data) as? JsonObject }.getOrNull() ?: return
        if ((message["load"] as? JsonPrimitive)?.intOrNull != generation) return
        when (message.text("t")) {
            "ready" -> {
                reply = replyProxy
                // A reloaded document starts from the states it was served with, not from what was sent since.
                served?.let {
                    shown = it.states
                    shownMissing = it.missing
                }
                // The insets may have changed while the page loaded.
                applyInsets()
                // A rebuilt page keeps the old scroll position; edit mode may then bring the selected module into view.
                if (scrollTo > 0) replyProxy.postMessage(buildJsonObject { put("t", "scroll"); put("top", scrollTo) }.toString())
                scrollTo = 0
                if (editing) applyEditing()
                if (fresh) graph.following.pageUses(key, emptySet(), replace = true)
                fresh = false
                graph.following.pageReady()
                if (served?.carries == true) graph.storageTaken()
                push(graph.entities.snapshot.value)
                listener.onOwnSettings(message.flag("settings"))
                listener.onReady(parseCssColor(message.text("background")))
                listener.onView(message.flag("away"))
                whenDrawn()
            }
            "need" -> {
                graph.following.pageUses(key, message.texts("ids").toSet(), replace = fresh)
                fresh = false
            }
            "call" -> call(message, replyProxy)
            "read" -> read(message, replyProxy)
            // Settings opens, and the phone buzzes, only right after a touch: a page cannot do either by itself.
            "settings" -> when {
                message.flag("open") -> if (inUse()) listener.onSettings()
                message["own"] is JsonPrimitive -> listener.onOwnSettings(message.flag("own"))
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
            "tap" -> if (inUse()) webView.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            // Choosing, moving and removing modules only counts while the user edits the dashboard, removing only after a touch.
            "module" -> if (editing) message.text("id")?.let { id -> listener.onModule(id, message.texts("leads")) }
            "popups" -> listener.onPopups(message.flag("open"))
            "look" -> listener.onLook(readLook(message), message.flag("dark"))
            "view" -> listener.onView(message.flag("away"))
            "drag" -> listener.onDrag(message.text("phase").orEmpty(), message.flag("bin"))
            "order" -> if (editing) {
                val ids = message.texts("ids")
                arranged = ids
                listener.onOrder(ids)
            }
            "remove" -> if (editing && inUse()) message.text("id")?.let(listener::onRemove)
        }
    }

    /**
     * Tells the listener once the WebView can draw the page as it is now. A page reports itself ready from its
     * script, before the WebView has drawn any of it; a window that showed its first frame on that word alone would
     * show an empty page. Should the WebView not answer, the page counts as drawn after [DRAWN_LIMIT].
     */
    private fun whenDrawn() {
        val load = generation
        var told = false
        val tell = Runnable {
            if (!told && !destroyed && load == generation) {
                told = true
                listener.onDrawn()
            }
        }
        webView.postVisualStateCallback(load.toLong(), object : WebView.VisualStateCallback() {
            override fun onComplete(requestId: Long) = tell.run()
        })
        webView.postDelayed(tell, DRAWN_LIMIT)
    }

    private fun push(snapshot: EntitySnapshot) {
        val proxy = reply ?: return
        post(proxy, statesMessage(snapshot, shown, shownMissing), snapshot)
    }

    /** Like [push], but builds the message off the main thread: after a reconnection nearly every state is new. */
    private suspend fun pushAside(snapshot: EntitySnapshot) {
        val proxy = reply ?: return
        val base = shown
        val baseMissing = shownMissing
        val text = withContext(Dispatchers.Default) { statesMessage(snapshot, base, baseMissing) }
        // A page that became ready meanwhile was sent the newest states already.
        if (reply === proxy && shown === base && shownMissing === baseMissing) post(proxy, text, snapshot)
    }

    private fun post(proxy: JavaScriptReplyProxy, text: String?, snapshot: EntitySnapshot) {
        if (text == null) return
        proxy.postMessage(text)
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
        // Checked here as well: a script that posts to the app directly passes the page's own check. A preview runs
        // code that is not on the dashboard yet, perhaps only pasted to look at it, so it never opens the home.
        val opens = action !in READ_ONLY && opensHome(action, data, target)
        val refused = when {
            opens && served?.preview == true -> HaError("preview", context.getString(R.string.problem_preview_home))
            action in READ_ONLY || inUse() -> null
            served?.preview == true -> HaError("preview", context.getString(R.string.problem_preview, action))
            opens -> HaError("touch", context.getString(R.string.problem_touch))
            else -> null
        }
        scope.launch {
            val answer = try {
                if (refused != null) throw refused
                val parts = action.split('.')
                if (parts.size != 2) throw HaError("invalid_format", action)
                success(id, (callAction(parts[0], parts[1], data, target) as? JsonObject)?.get("response"))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failure(id, e)
            }
            proxy.postMessage(answer.toString())
        }
    }

    /** Whether the user touched the page, pressed a key or clicked through TalkBack on it a moment ago, or is typing into it. */
    private fun inUse(): Boolean = SystemClock.uptimeMillis() - lastInput <= INPUT_WINDOW ||
        webView.hasFocus() && ViewCompat.getRootWindowInsets(webView)?.isVisible(WindowInsetsCompat.Type.ime()) == true

    /** Answers a page that reads what the states do not hold: the areas, a past or a scene's settings ([HomeReads]). */
    private fun read(message: JsonObject, proxy: JavaScriptReplyProxy) {
        val id = (message["id"] as? JsonPrimitive)?.intOrNull ?: return
        scope.launch {
            val answer = try {
                val response = when (val what = message.text("what")) {
                    "areas" -> HomeReads.areas(graph.connection)
                    "history" -> {
                        val ids = message.texts("ids").filter(EntityIdPattern::matches)
                        val hours = (message["hours"] as? JsonPrimitive)?.doubleOrNull?.roundToInt() ?: DEFAULT_HOURS
                        if (ids.isEmpty()) JsonObject(emptyMap()) else HomeReads.history(graph.connection, ids, hours)
                    }
                    "scene" -> {
                        val scene = message.text("scene")?.takeIf { it.startsWith("scene.") && EntityIdPattern.matches(it) }
                        scene?.let { sceneConfigId(it) }?.let { graph.sceneSettings(it) }
                    }
                    else -> throw HaError("unknown_read", what.orEmpty())
                }
                success(id, response)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failure(id, e)
            }
            // A long past makes a long text, so it is written off the main thread.
            val text = withContext(Dispatchers.Default) { answer.toString() }
            proxy.postMessage(text)
        }
    }

    /**
     * The ID a scene has in Home Assistant's editor, from its state. A scene not followed yet, such as one a script
     * names only as it runs, is followed first; null where Home Assistant does not know the scene.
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

    private fun success(id: Int, response: JsonElement?) = buildJsonObject {
        put("t", "result")
        put("id", id)
        put("ok", true)
        put("response", response ?: JsonNull)
    }

    private fun failure(id: Int, e: Exception) = buildJsonObject {
        put("t", "result")
        put("id", id)
        put("ok", false)
        put("error", describe(e))
    }

    private inner class Client : WebViewClient() {
        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
            val url = request.url
            // Only the dashboard is ever shown: a form that a script sends elsewhere does not take its place.
            if (!url.isPage()) return if (request.isForMainFrame && url.scheme in WEB) status(403, "Forbidden") else null
            val path = url.path.orEmpty()
            val current = page
            return when {
                request.method != "GET" -> status(405, "Method Not Allowed")
                // The login's answer comes back to this host, where no page may ever read it.
                path.startsWith("/auth") -> status(404, "Not Found")
                path == "/" -> current?.let { serve(it, request.isForMainFrame) } ?: status(404, "Not Found")
                path == "/_malu/runtime.js" -> asset("web/runtime.js", "text/javascript")
                path == "/_malu/base.css" -> asset("web/base.css", "text/css")
                path == PageBuilder.CABIN_PATH -> cabin()
                path.startsWith(PageBuilder.FONT_PATH) -> font(path.removePrefix(PageBuilder.FONT_PATH).substringBefore('.'))
                path.startsWith(PageBuilder.SCRIPT_PATH) ->
                    current?.scripts?.get(path.removePrefix(PageBuilder.SCRIPT_PATH).removeSuffix(".js"))
                        ?.let { text("text/javascript", it) } ?: status(404, "Not Found")
                path == IMAGE_PATH -> image(url.getQueryParameter("url"))
                path.startsWith("/_malu/") -> status(404, "Not Found")
                else -> forward(request)
            }
        }

        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            val url = request.url
            if (!request.isForMainFrame) return false
            if (url.isPage() && url.path.orEmpty().let { it.isEmpty() || it == "/" }) return false
            // Only a tap leads out of the app, never a page's script on its own.
            if (!request.hasGesture()) return true
            val outside = when {
                url.host == PageBuilder.HOST -> {
                    if (!url.isPage()) return true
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
            var response = forwardHttp.newCall(builder.build()).execute()
            // Home Assistant's own answers only: another server's would land in the page's origin.
            var hops = 0
            while (hops++ < MOST_REDIRECTS) {
                val next = response.takeIf { it.isRedirect }?.header("Location")?.let { response.request.url.resolve(it) }
                if (next == null || next.scheme != target.scheme || next.host != target.host || next.port != target.port) break
                response.close()
                response = forwardHttp.newCall(builder.url(next).build()).execute()
            }
            val code = if (response.code in 300..399) 502 else response.code
            val type = response.body.contentType()
            val headers = response.headers.names()
                .filter { it.lowercase() in FORWARDED_RESPONSE_HEADERS }
                .associateWith { response.headers.values(it).joinToString(", ") } + FORWARDED_GUARD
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

    private fun serve(current: Page, mainFrame: Boolean): WebResourceResponse {
        if (mainFrame) {
            served = current
            fresh = true
        }
        return text("text/html", PageBuilder.forLoad(current.html, generation, opening = mainFrame && listener.opening()))
    }

    // Redirects are followed by hand, within Home Assistant; see forward().
    private val forwardHttp by lazy { graph.proxyHttp.newBuilder().followRedirects(false).followSslRedirects(false).build() }

    private val imageHttp by lazy { graph.proxyHttp.newBuilder().socketFactory(BeyondThePhone).build() }

    /**
     * A picture the page names by its address, fetched by the app: a page served over https may not load one over
     * plain http, such as from a recipe server at home. Only pictures pass, and nothing of the login goes along.
     */
    private fun image(source: String?): WebResourceResponse {
        val target = imageTarget(source) ?: return status(400, "Bad Request")
        return try {
            val response = imageHttp.newCall(Request.Builder().url(target).header("Accept", "image/*").build()).execute()
            val type = response.body.contentType()
            if (!response.isSuccessful || type?.type != "image" || response.body.contentLength() > MOST_IMAGE_BYTES) {
                val code = if (response.isSuccessful) 415 else 502
                response.close()
                return status(code, "Not A Picture")
            }
            val body = CappedStream(response.body.byteStream(), MOST_IMAGE_BYTES)
            WebResourceResponse("${type.type}/${type.subtype}", null, 200, "OK", IMAGE_HEADERS, body)
        } catch (e: IOException) {
            status(502, "Bad Gateway")
        }
    }

    /** Cabin, the Malu style's typeface, which the app brings along (SIL Open Font License, beside it in the assets). */
    private fun cabin() = WebResourceResponse("font/woff2", null, 200, "OK", LONG_CACHE, context.assets.open("web/cabin.woff2"))

    /** A font from the phone; it never changes under its ID, so the page may keep it. */
    private fun font(id: String): WebResourceResponse {
        val face = graph.fonts.fonts.value.firstOrNull { it.id == id } ?: return status(404, "Not Found")
        val file = graph.fonts.file(face)
        if (!file.exists()) return status(404, "Not Found")
        return WebResourceResponse("font/${face.format}", null, 200, "OK", LONG_CACHE, file.inputStream())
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
        private const val BRIDGE = "maluNative"
        /** The past a page reads when it names no span, in hours. */
        private const val DEFAULT_HOURS = 24
        private const val SCENE_WAIT = 10_000L
        /** How long after a touch the preview runs actions: as long as a tap counts in the page. */
        private const val INPUT_WINDOW = 5_000L
        /** Actions that only read, which the preview runs without a tap, as the runtime does. */
        private val READ_ONLY = setOf("weather.get_forecasts", "calendar.get_events", "todo.get_items")
        private val counter = AtomicInteger()
        private val NO_STORE = mapOf("Cache-Control" to "no-store")
        private val LONG_CACHE = mapOf("Cache-Control" to "max-age=31536000, immutable")
        private const val IMAGE_PATH = "/_malu/image"
        private const val MOST_IMAGE_BYTES = 20L * 1024 * 1024
        // The WebView answers within a frame or two; this only keeps a start from waiting on one that does not.
        private const val DRAWN_LIMIT = 250L
        // A picture opened as a document, such as an SVG in an iframe, runs no script in the page's origin.
        private val IMAGE_HEADERS = mapOf(
            "Cache-Control" to "max-age=3600",
            "Content-Security-Policy" to "sandbox; default-src 'none'; img-src data:; style-src 'unsafe-inline'",
            "X-Content-Type-Options" to "nosniff",
        )
        private val EXTERNAL_SCHEMES = setOf("http", "https", "mailto", "tel", "sms", "geo")
        private val WEB = setOf("http", "https")
        /** No message of a page comes near this; a larger one is not read at all. */
        private const val MOST_MESSAGE = 1 shl 20
        private const val MOST_REDIRECTS = 3
        // A document from Home Assistant, such as a picture in an iframe, runs in an origin of its own, not the page's.
        private val FORWARDED_GUARD = mapOf(
            "Content-Security-Policy" to "sandbox allow-scripts allow-forms allow-popups",
            "X-Content-Type-Options" to "nosniff",
        )
        // No conditional headers: a WebResourceResponse cannot carry a 304, and the HTTP cache revalidates by itself.
        private val FORWARDED_REQUEST_HEADERS = listOf("Accept", "Range")
        private val FORWARDED_RESPONSE_HEADERS =
            setOf("cache-control", "content-range", "accept-ranges", "etag", "last-modified", "expires")

        /** A new host, or null when this device has no usable WebView. */
        fun create(context: Context, graph: AppGraph, scope: CoroutineScope, listener: Listener): PageHost? {
            val webView = try {
                if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) return null
                PageView(context)
            } catch (e: Exception) {
                return null
            }
            warmUpRenderer(webView)
            return PageHost(webView, graph, scope, listener)
        }

        /** Starts the page's renderer process while the page is still being built, where the WebView can. */
        @OptIn(Profile.ExperimentalWarmUpRendererProcess::class)
        private fun warmUpRenderer(webView: WebView) {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE) &&
                WebViewFeature.isFeatureSupported(WebViewFeature.WARM_UP_RENDERER_PROCESS)
            ) {
                WebViewCompat.getProfile(webView).warmUpRendererProcess()
            }
        }

        /** Reads the page's `rgb(…)` and `rgba(…)` colors as ARGB; a translucent color counts as none. */
        private fun parseCssColor(value: String?): Int? {
            val numbers = Regex("""[\d.]+""").findAll(value ?: return null).mapNotNull { it.value.toFloatOrNull() }.toList()
            if (numbers.size < 3) return null
            val alpha = numbers.getOrNull(3) ?: 1f
            if (alpha < 0.99f) return null
            val (red, green, blue) = numbers.take(3).map { it.roundToInt().coerceIn(0, 255) }
            return (0xFF shl 24) or (red shl 16) or (green shl 8) or blue
        }

        /**
         * The look a page reported ({t: "look", dark, look}) for the app's screens above the dashboard; null where it
         * declares nothing the app can use.
         */
        fun readLook(message: JsonObject): DashboardLook? {
            val look = message["look"] as? JsonObject ?: return null
            fun color(key: String) = parseCssColor(look.text(key))
            val read = DashboardLook(
                page = color("page"),
                surface = color("surface"),
                raised = color("raised"),
                ink = color("ink"),
                inkMuted = color("inkMuted"),
                radius = (look["radius"] as? JsonPrimitive)?.floatOrNull?.takeIf { it.isFinite() && it >= 0f },
                dark = message.flag("dark"),
            )
            return read.takeIf { it.colored || it.radius != null }
        }

        /** The message with what [snapshot] holds beyond the states a page was sent; null where nothing is new. */
        internal fun statesMessage(snapshot: EntitySnapshot, shown: Map<String, EntityState>, shownMissing: Set<String>): String? {
            val changed = snapshot.entities.filter { (id, entity) -> shown[id] != entity }
            val removed = shown.keys - snapshot.entities.keys
            val missingChanged = snapshot.missing != shownMissing
            if (changed.isEmpty() && removed.isEmpty() && !missingChanged) return null
            val message = buildJsonObject {
                put("t", "states")
                put("changed", JsonObject(changed.mapValues { HaJson.encodeToJsonElement(EntityState.serializer(), it.value) }))
                put("removed", JsonArray(removed.map(::JsonPrimitive)))
                if (missingChanged) put("missing", JsonArray(snapshot.missing.map(::JsonPrimitive)))
            }
            return message.toString()
        }
    }
}

private fun JsonObject.text(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull

private fun JsonObject.flag(key: String): Boolean = (this[key] as? JsonPrimitive)?.booleanOrNull == true

private fun JsonObject.texts(key: String): List<String> =
    (this[key] as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.contentOrNull }

/**
 * Whether an action may open the home: unlocking a door, disarming the alarm, moving a garage door or another cover,
 * opening a water valve, also through an action of another domain that names one or reaches one through an area or a
 * group. A page's script runs these only right after a touch, never on its own, such as while nobody is home.
 */
internal fun opensHome(action: String, data: JsonObject, target: JsonObject?): Boolean {
    // Home Assistant reads actions and entity IDs in any case.
    val domain = action.trim().lowercase().substringBefore('.')
    if (domain in GUARDED) return true
    val parts = listOfNotNull(data, target)
    // An entity may stand anywhere in what is sent, also as a key, as in the states that scene.apply sets.
    val ids = parts.flatMap(::words).map { it.trim().lowercase() }.filter(EntityIdPattern::matches)
    if (ids.any { it.substringBefore('.') in GUARDED }) return true
    // An area, device, floor, label or group, or all entities at once, may hold a cover or valve, which the actions
    // that serve every domain then reach.
    return domain == "homeassistant" && (
        ids.any { it.startsWith("group.") } ||
            parts.any { part -> INDIRECT.any { part[it] != null && part[it] != JsonNull } } ||
            parts.any { part -> (part["entity_id"] as? JsonPrimitive)?.contentOrNull?.trim().equals("all", ignoreCase = true) }
        )
}

/** Every key and text in [element], lists of IDs split where Home Assistant splits them. */
private fun words(element: JsonElement): List<String> = when (element) {
    is JsonObject -> element.flatMap { (key, value) -> listOf(key) + words(value) }
    is JsonArray -> element.flatMap(::words)
    is JsonPrimitive -> if (element.isString) element.content.split(',') else emptyList()
}

private val GUARDED = setOf("lock", "alarm_control_panel", "cover", "valve")
private val INDIRECT = setOf("area_id", "device_id", "floor_id", "label_id")

/** The address of a picture a page asks the app to fetch: http or https with a host, nothing else. */
internal fun imageTarget(source: String?): HttpUrl? = source?.trim()?.toHttpUrlOrNull()?.takeIf { it.host.isNotEmpty() }

/** Where a rebuilt page loads over [shown]; null where WebView would only jump to the fragment, so it must reload. */
internal fun rebuiltAddress(shown: String?): String? {
    val view = shown?.substringAfter('#', "").orEmpty()
    return when {
        view.isEmpty() -> "${PageBuilder.ORIGIN}/"
        shown?.substringBefore('#') == "${PageBuilder.ORIGIN}/" -> null
        else -> "${PageBuilder.ORIGIN}/#$view"
    }
}

/** Ends a body that runs longer than [left] bytes with an error, also where its length was not announced. */
internal class CappedStream(input: InputStream, private var left: Long) : FilterInputStream(input) {
    override fun read(): Int = super.read().also { if (it >= 0) spend(1) }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
        super.read(buffer, offset, length).also { if (it > 0) spend(it.toLong()) }

    override fun skip(count: Long): Long = super.skip(count.coerceAtMost(left + 1)).also(::spend)

    private fun spend(count: Long) {
        left -= count
        if (left < 0) throw IOException("Longer than allowed")
    }
}

/** Whether [this] is on the page's own origin: https on the default port, where the app serves the dashboard. */
private fun Uri.isPage(): Boolean = scheme == "https" && host == PageBuilder.HOST && (port == -1 || port == 443)

package io.github.hazymorning.balm

import android.app.Activity
import android.graphics.Rect
import android.os.Build
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Configurator
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import io.github.hazymorning.balm.ha.HaJson
import io.github.hazymorning.balm.web.PageBuilder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern
import kotlin.math.roundToInt

const val WAIT = 20_000L
private const val SETTINGS_WAIT = 60_000L
private const val TAP_ANSWER = 5_000L
private const val PRESS_LENGTH = 50L

// The editor's preview is a WebView too; only the dashboard's frame carries this id.
val DASHBOARD: BySelector = By.res(Pattern.compile(".*:id/dashboard"))

// Until the runtime is ready, modules are hidden and taps go nowhere.
const val READY = "document.documentElement.classList.contains('balm-ready')"

fun <T : Any> eventually(what: String, timeout: Long = WAIT, check: () -> T?): T {
    val end = SystemClock.elapsedRealtime() + timeout
    var last: Throwable? = null
    while (true) {
        try {
            check()?.let { return it }
        } catch (e: AssertionError) {
            last = e
        } catch (e: Exception) {
            last = e
        }
        if (SystemClock.elapsedRealtime() > end) throw AssertionError("$what: not within $timeout ms", last)
        SystemClock.sleep(25)
    }
}

fun until(what: String, timeout: Long = WAIT, condition: () -> Boolean) {
    eventually(what, timeout) { condition().takeIf { it } }
}

class App : AutoCloseable {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    val device: UiDevice = UiDevice.getInstance(instrumentation)
    val graph get() = instrumentation.targetContext.graph
    private val scenario: ActivityScenario<MainActivity> = ActivityScenario.launch(MainActivity::class.java)

    // On the emulator's software renderer a page that has just appeared can hold the main thread for seconds; closed
    // then, the window would not answer its loss of focus in time.
    override fun close() {
        instrumentation.waitForIdleSync()
        scenario.close()
    }

    fun find(selector: BySelector, timeout: Long = WAIT): UiObject2 = try {
        eventually("$selector on screen", timeout) { fresh().findObject(selector) }
    } catch (e: AssertionError) {
        // What the screen showed instead, for the report.
        val screen = ByteArrayOutputStream().also { device.dumpWindowHierarchy(it) }.toString()
        throw AssertionError("${e.message}; the screen held: $screen", e.cause)
    }

    fun findAll(selector: BySelector): List<UiObject2> = fresh().findObjects(selector)

    fun shows(selector: BySelector): Boolean = fresh().hasObject(selector)

    // The system drops events of windows it has not listed yet, and Compose sends none to the test's accessibility
    // client, so a tree read too early would stay cached.
    private fun fresh(): UiDevice {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            instrumentation.getUiAutomation(Configurator.getInstance().uiAutomationFlags).clearCache()
        }
        return device
    }

    fun shell(command: String): String = device.executeShellCommand(command)

    // A busy emulator can take seconds to answer a touch, so a tap that came to nothing is tried again.
    fun openSettings() {
        eventually("the settings", SETTINGS_WAIT) {
            if (!shows(By.res("open-module"))) {
                if (has(".balm-settings")) tap(".balm-settings") else find(By.res("open-settings"), TAP_ANSWER).click()
            }
            find(By.res("open-module"), TAP_ANSWER)
        }
    }

    fun type(text: String) {
        shell("input text $text")
    }

    fun page(script: String): JsonElement {
        val answer = ArrayBlockingQueue<String>(1)
        scenario.onActivity { activity ->
            val web = dashboard(activity) ?: throw AssertionError("the dashboard is not on screen")
            web.evaluateJavascript(script) { answer.put(it ?: "null") }
        }
        return HaJson.parseToJsonElement(answer.poll(10, TimeUnit.SECONDS) ?: throw AssertionError("the page did not answer"))
    }

    fun pageText(script: String): String? = (page(script) as? JsonPrimitive)?.contentOrNull

    fun has(selector: String): Boolean = pageText("String($READY && document.querySelector(${quote(selector)}) !== null)") == "true"

    fun tap(selector: String) {
        val box = bounds(selector)
        press(box.centerX(), box.centerY())
    }

    // UiDevice.click lifts the finger only once the app has taken the press, so on a busy emulator a tap can last long
    // enough to count as a long press, which a page does not take as a click.
    fun press(x: Int, y: Int) {
        val down = SystemClock.uptimeMillis()
        for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
            val time = if (action == MotionEvent.ACTION_DOWN) down else down + PRESS_LENGTH
            if (action == MotionEvent.ACTION_UP) SystemClock.sleep(PRESS_LENGTH)
            val event = MotionEvent.obtain(down, time, action, x.toFloat(), y.toFloat(), 0)
            event.source = InputDevice.SOURCE_TOUCHSCREEN
            check(instrumentation.uiAutomation.injectInputEvent(event, false)) { "the touch at $x, $y was refused" }
            event.recycle()
        }
    }

    fun bounds(selector: String): Rect {
        val edges = page(
            """(() => {
                const element = document.querySelector(${quote(selector)});
                // Instantly: a smooth scroll would still be moving when the box is measured.
                element.scrollIntoView({ block: "center", behavior: "instant" });
                const box = element.getBoundingClientRect();
                return [box.left, box.top, box.right, box.bottom];
            })()""",
        ).jsonArray.map { it.jsonPrimitive.double }
        val origin = IntArray(2)
        var density = 1f
        scenario.onActivity { activity ->
            val web = dashboard(activity) ?: throw AssertionError("the dashboard is not on screen")
            web.getLocationOnScreen(origin)
            density = web.resources.displayMetrics.density
        }
        SystemClock.sleep(300) // the scroll reaches the screen with the next frames
        return Rect(
            origin[0] + (edges[0] * density).roundToInt(),
            origin[1] + (edges[1] * density).roundToInt(),
            origin[0] + (edges[2] * density).roundToInt(),
            origin[1] + (edges[3] * density).roundToInt(),
        )
    }

    /** A finger put down at the first point, held for [rest] ms, then moved through the others, one each [step] ms. */
    fun swipe(points: List<IntArray>, rest: Long, step: Long) {
        val down = SystemClock.uptimeMillis()
        fun send(action: Int, point: IntArray) {
            val event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, point[0].toFloat(), point[1].toFloat(), 0)
            event.source = InputDevice.SOURCE_TOUCHSCREEN
            check(instrumentation.uiAutomation.injectInputEvent(event, false)) { "the swipe at ${point.toList()} was refused" }
            event.recycle()
        }
        send(MotionEvent.ACTION_DOWN, points.first())
        SystemClock.sleep(rest)
        for (point in points.drop(1)) {
            SystemClock.sleep(step)
            send(MotionEvent.ACTION_MOVE, point)
        }
        send(MotionEvent.ACTION_UP, points.last())
    }

    private fun dashboard(activity: Activity): WebView? =
        webViews(activity.window.decorView).firstOrNull { it.isShown && it.url?.startsWith(PageBuilder.ORIGIN) == true }

    private fun webViews(view: View): List<WebView> = when (view) {
        is WebView -> listOf(view)
        is ViewGroup -> (0 until view.childCount).flatMap { webViews(view.getChildAt(it)) }
        else -> emptyList()
    }
}

fun quote(text: String): String = JsonPrimitive(text).toString()

class HomeAssistant {
    private val arguments = InstrumentationRegistry.getArguments()
    val url: HttpUrl = (arguments.getString("haUrl") ?: "http://10.0.2.2:8123").toHttpUrl()
    val username: String = arguments.getString("haUsername") ?: "balm"
    val password: String = arguments.getString("haPassword") ?: "balm-test-password"
    private val http = OkHttpClient()

    private val token: String by lazy {
        val clientId = url.toString()
        val flow = post("/auth/login_flow", buildJsonObject {
            put("client_id", clientId)
            put("handler", buildJsonArray { add(JsonPrimitive("homeassistant")); add(JsonNull) })
            put("redirect_uri", "$clientId?auth_callback=1")
        })
        val done = post("/auth/login_flow/${flow.getValue("flow_id").jsonPrimitive.content}", buildJsonObject {
            put("username", username)
            put("password", password)
            put("client_id", clientId)
        })
        val form = FormBody.Builder()
            .add("grant_type", "authorization_code")
            .add("code", done.getValue("result").jsonPrimitive.content)
            .add("client_id", clientId)
            .build()
        val request = Request.Builder().url(url.newBuilder().encodedPath("/auth/token").build()).post(form).build()
        http.newCall(request).execute().use { HaJson.parseToJsonElement(it.body.string()).jsonObject }
            .getValue("access_token").jsonPrimitive.content
    }

    fun entity(id: String): JsonObject {
        val request = Request.Builder().url(url.newBuilder().encodedPath("/api/states/$id").build())
            .header("Authorization", "Bearer $token").build()
        return http.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "$id: HTTP ${response.code}" }
            HaJson.parseToJsonElement(response.body.string()).jsonObject
        }
    }

    fun state(id: String): String = entity(id).getValue("state").jsonPrimitive.content

    fun call(action: String, id: String) {
        post("/api/services/${action.replace('.', '/')}", buildJsonObject { put("entity_id", id) }, token)
    }

    private fun post(path: String, body: JsonObject, bearer: String? = null): JsonObject {
        val builder = Request.Builder().url(url.newBuilder().encodedPath(path).build())
            .post(body.toString().toRequestBody("application/json".toMediaType()))
        if (bearer != null) builder.header("Authorization", "Bearer $bearer")
        return http.newCall(builder.build()).execute().use { response ->
            val text = response.body.string()
            check(response.isSuccessful) { "$path: HTTP ${response.code} $text" }
            val parsed = HaJson.parseToJsonElement(text)
            parsed as? JsonObject ?: JsonObject(emptyMap())
        }
    }
}

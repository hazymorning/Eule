package io.github.hazymorning.balm

import android.app.Activity
import android.content.ClipboardManager
import android.content.res.Configuration
import android.net.ConnectivityManager
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.SystemClock
import android.util.Log
import android.util.Xml
import androidx.core.view.WindowCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import io.github.hazymorning.balm.data.BlockKind
import io.github.hazymorning.balm.ha.ConnectionStatus
import io.github.hazymorning.balm.ha.HaJson
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

// One-off checks on an emulator of what the flow test does not cover; they leave the repository once they ran.
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class ChecksTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private val ha = HomeAssistant()
    private val slow = 120_000L
    private val rest = Rest()

    private fun str(id: Int, vararg args: Any): String = context.getString(id, *args)
    private fun log(text: String) { Log.i("BalmCheck", text) }
    private fun modules() = InstrumentationRegistry.getInstrumentation().targetContext.graph.library.library.value.of(BlockKind.MODULE)

    private fun resumed(): Activity? {
        var activity: Activity? = null
        instrumentation.runOnMainSync {
            activity = ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).firstOrNull()
        }
        return activity
    }

    private fun App.settings() {
        find(By.res("open-settings"), slow).click()
        find(By.res("open-module"), slow)
    }

    /** The settings keep the server at their end, below the first screen. */
    private fun App.openConnection() {
        val list = find(By.scrollable(true), slow)
        for (step in 1..6) if (!list.scroll(Direction.DOWN, 1f)) break
        find(By.res("open-connection"), slow).click()
    }

    /** Taps a page element until [shown] appears, and logs where each tap went: a page can still move under a tap. */
    private fun App.tapFor(selector: String, shown: BySelector): UiObject2 {
        for (attempt in 1..3) {
            val box = bounds(selector)
            log("tap $selector at $box, page height ${pageText("String(document.documentElement.scrollHeight)")}, scrolled ${pageText("String(scrollY)")}")
            press(box.centerX(), box.centerY())
            device.wait(Until.findObject(shown), 10_000)?.let { found ->
                if (attempt > 1) log("$selector needed $attempt taps")
                return found
            }
        }
        throw AssertionError("not on screen after three taps on $selector: $shown")
    }

    private fun App.backToDashboard() {
        repeat(6) {
            if (!device.hasObject(By.res("open-settings"))) {
                device.pressBack()
                SystemClock.sleep(1_500)
            }
        }
        find(By.res("open-settings"), slow)
    }

    @Test
    fun c01_emptyStates(): Unit = App().use { app ->
        app.settings()
        app.find(By.res("open-script"), slow).click()
        app.find(By.text(str(R.string.scripts_empty)), slow)
        app.find(By.text(str(R.string.scripts_empty_message)), slow)
        app.find(By.text(str(R.string.scripts_new)), slow)
        app.find(By.text(str(R.string.import_file)), slow)
        log("empty list: title, message, create and import shown")
        app.backToDashboard()

        val ids = modules().filter { it.enabled }.map { it.id }
        ids.forEach { app.graph.library.setEnabled(it, false) }
        app.find(By.res("dashboard-empty"), slow)
        app.find(By.text(str(R.string.dashboard_empty_title)), slow)
        app.find(By.text(str(R.string.dashboard_empty_action)), slow)
        log("empty dashboard: title and action shown")
        ids.forEach { app.graph.library.setEnabled(it, true) }
        until("modules back", slow) { app.has("section.module") }
    }

    @Test
    fun c02_lists(): Unit = App().use { app ->
        app.settings()
        for ((kind, create) in listOf("style" to R.string.styles_new, "script" to R.string.scripts_new)) {
            app.find(By.res("open-$kind"), slow).click()
            // An empty list offers this action in its message instead of the button at the bottom.
            app.find(By.text(str(create)), slow).click()
            app.find(By.res("block-name"), slow).text = "Check $kind"
            app.find(By.res("confirm-name"), slow).click()
            app.find(By.res("code"), slow)
            until("$kind created", slow) { app.graph.library.library.value.blocks.any { it.name == "Check $kind" } }
            app.device.pressBack()
            app.find(By.res("new-block"), slow)
            app.device.pressBack()
            app.find(By.res("open-module"), slow)
            log("$kind: created and named")
        }
        app.find(By.res("open-module"), slow).click()
        app.find(By.res("block"), slow)
        val first = modules().first()

        app.device.findObjects(By.res("block-enabled"))[0].click()
        until("disabled", slow) { !modules().first().enabled }
        app.device.findObjects(By.res("block-enabled"))[0].click()
        until("enabled", slow) { modules().first().enabled }
        log("enable/disable ok")

        val count = modules().size
        app.find(By.desc(str(R.string.block_more, first.name)), slow).click()
        app.find(By.text(str(R.string.block_duplicate)), slow).click()
        val copyName = str(R.string.block_copy_name, first.name)
        until("duplicated", slow) { modules().size == count + 1 && modules()[1].name == copyName && modules()[1].content == first.content }
        log("duplicate ok")

        app.find(By.desc(str(R.string.block_more, copyName)), slow).click()
        app.find(By.text(str(R.string.action_delete)), slow).click()
        until("deleted", slow) { modules().size == count }
        app.find(By.text(str(R.string.action_undo)), slow).click()
        until("restored", slow) { modules().size == count + 1 && modules()[1].name == copyName }
        log("delete + undo ok")

        val before = modules().map { it.id }
        val rows = app.device.findObjects(By.res("block"))
        val a = rows[0].visibleBounds
        val b = rows[1].visibleBounds
        app.device.drag(a.left + 60, a.centerY(), a.left + 60, b.centerY() + 40, 120)
        until("reordered", slow) { modules().map { it.id } != before }
        val after = modules().map { it.id }
        log("reorder: $before -> $after")
        assertEquals(before[0], after[1])
        assertEquals(before[1], after[0])
        // put it back
        val rows2 = app.device.findObjects(By.res("block"))
        val c = rows2[0].visibleBounds
        val d = rows2[1].visibleBounds
        app.device.drag(c.left + 60, c.centerY(), c.left + 60, d.centerY() + 40, 120)
        until("reordered back", slow) { modules().map { it.id } == before }
        log("reorder ok")
    }

    @Test
    fun c03_editor(): Unit = App().use { app ->
        val block = app.graph.library.add(BlockKind.MODULE, "Check editor", "<p>start</p>")
        app.settings()
        app.find(By.res("open-module"), slow).click()
        app.find(By.textContains("Check editor"), slow).click()
        app.find(By.res("code"), slow).text = "<p id=\"pv\">{{ switch.ac }}</p>\n{{ light."
        val suggestion = eventually("light suggestions", slow) {
            app.device.findObjects(By.res("suggestion")).firstOrNull { node ->
                node.text?.contains("light.") == true || node.findObject(By.textStartsWith("light.")) != null
            }
        }
        log("suggestions: " + app.device.findObjects(By.res("suggestion")).joinToString { it.text ?: it.findObject(By.textStartsWith("light."))?.text ?: "?" })
        suggestion.click()
        until("completed", slow) { app.find(By.res("code")).text.contains(Regex("\\{\\{ light\\.[a-z_]+")) }
        log("completion: " + app.find(By.res("code")).text.replace("\n", "\\n"))
        app.find(By.desc(str(R.string.editor_undo)), slow).click()
        until("undone", slow) { app.find(By.res("code")).text.endsWith("{{ light.") }
        app.find(By.desc(str(R.string.editor_redo)), slow).click()
        until("redone", slow) { app.find(By.res("code")).text.contains(Regex("\\{\\{ light\\.[a-z_]+")) }
        log("undo/redo ok")

        app.find(By.res("code")).text = "<div><p id=\"pv\">{{ switch.ac }}</p>\n<button data-action=\"light.fly\">x</button>"
        val problems = app.find(By.res("problems"), slow)
        log("problems bar: " + (problems.text ?: problems.findObject(By.textContains("problem"))?.text))
        problems.click()
        app.find(By.textContains("light.fly"), slow)
        log("problem list ok")

        val expected = ha.state("switch.ac")
        until("preview with the real state", slow) { app.pageText("document.querySelector('#pv')?.textContent ?? null") == expected }
        log("preview shows $expected")
        val next = if (expected == "on") "off" else "on"
        ha.call("switch.turn_$next", "switch.ac")
        until("preview live", slow) { app.pageText("document.querySelector('#pv')?.textContent ?? null") == next }
        log("preview live ok")
        until("saved", slow) { app.graph.library.library.value[block.id]?.content?.startsWith("<div><p id=\"pv\">") == true }
        log("autosave ok")
        app.backToDashboard()
        app.graph.library.delete(block.id)
    }

    @Test
    fun c04_messagesAndImages(): Unit = App().use { app ->
        val block = app.graph.library.add(
            BlockKind.MODULE, "Check messages",
            """<p id="m-text">{{ light.nope }}</p><button id="m-missing" data-entity="light.nope" data-action="light.toggle">missing</button>""" +
                """<button id="m-params" data-entity="switch.ac" data-action="switch.turn_on" data-params='{broken'>params</button>""" +
                """<button id="m-fail" data-entity="switch.ac" data-action="homeassistant.does_not_exist">fail</button><p id="m-bad">{{ sensor.temp_ }}</p>""" +
                """<img id="m-img" src="/static/icons/favicon-192x192.png" alt="" width="48" height="48"><img id="m-cam" src="{{ camera.demo_camera.entity_picture }}" alt="" width="64" height="48">""",
        )
        try {
            messages(app)
        } finally {
            app.graph.library.delete(block.id)
        }
    }

    private fun messages(app: App) {
        until("module", slow) { app.has("#m-missing") }
        log("missing: text=" + app.pageText("document.querySelector('#m-text').textContent") + " state=" + app.pageText("document.querySelector('#m-missing').dataset.state"))
        app.tapFor("#m-missing", By.text(str(R.string.problem_entity, "light.nope")))
        log("missing message ok")
        app.tapFor("#m-params", By.text(str(R.string.problem_params_json, "switch.turn_on")))
        log("params message ok")
        val failed = app.tapFor("#m-fail", By.textStartsWith(str(R.string.problem_failed, "homeassistant.does_not_exist", "").trim()))
        log("failed action message: " + failed.text)
        assertTrue(failed.text.length > str(R.string.problem_failed, "homeassistant.does_not_exist", "").length)
        log("bad id: text=" + app.pageText("document.querySelector('#m-bad').textContent"))
        assertEquals("⚠ sensor.temp_", app.pageText("document.querySelector('#m-bad').textContent"))
        until("image", slow) { app.pageText("String(document.querySelector('#m-img').naturalWidth)")?.toIntOrNull()?.let { it > 0 } == true }
        log("image ok")
        log("camera src=" + app.pageText("document.querySelector('#m-cam').getAttribute('src')") + " width=" + app.pageText("String(document.querySelector('#m-cam').naturalWidth)"))
        until("camera image", slow) { app.pageText("String(document.querySelector('#m-cam').naturalWidth)")?.toIntOrNull()?.let { it > 0 } == true }
        log("camera image ok")
    }

    @Test
    fun c05_files(): Unit = App().use { app ->
        app.settings()
        app.find(By.text(str(R.string.backup_share)), slow).click()
        val chooser = app.device.wait(Until.hasObject(By.pkg(Pattern.compile("com.android.intentresolver|android"))), slow)
        log("share sheet: $chooser, title shown: " + app.device.hasObject(By.textStartsWith("balm-backup")))
        assertTrue(chooser)
        app.device.pressBack()
        app.find(By.res("open-module"), slow)

        val block = app.graph.library.add(BlockKind.MODULE, "Check export", "<p id=\"x\">exported</p>")
        val name = "Check-export.html"
        app.find(By.res("open-module"), slow).click()
        app.find(By.desc(str(R.string.block_more, "Check export")), slow).click()
        app.find(By.text(str(R.string.block_export)), slow).click()
        val save = app.find(By.text(Pattern.compile("(?i)save")).clickable(true), slow)
        log("documents ui: " + app.device.currentPackageName + ", file field: " + app.device.findObject(By.textStartsWith("Check-export"))?.text)
        save.click()
        app.find(By.res("new-block"), slow)
        val listed = app.shell("ls /sdcard/Download/")
        log("downloads: $listed")
        app.graph.library.delete(block.id)
        val count = app.graph.library.library.value.blocks.size
        app.device.pressBack()
        app.find(By.text(str(R.string.import_file)), slow).click()
        app.find(By.text(name), slow).click()
        until("imported", slow) { app.graph.library.library.value.blocks.size == count + 1 }
        val imported = app.graph.library.library.value.blocks.last()
        log("imported: ${imported.kind} ${imported.name} ${imported.content}")
        assertEquals("<p id=\"x\">exported</p>", imported.content)
        app.find(By.textContains("added"), slow)
        app.graph.library.delete(imported.id)

        // Last: Android then shows its own clipboard preview over the lower part of the screen.
        app.backToDashboard()
        app.settings()
        app.find(By.res("copy-template"), slow).click()
        app.find(By.text(str(R.string.template_copied)), slow)
        var clip = ""
        instrumentation.runOnMainSync {
            clip = context.getSystemService(ClipboardManager::class.java).primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
        }
        log("template: ${clip.length} chars, has switch.ac: ${clip.contains("switch.ac")}, has data-action: ${clip.contains("data-action")}")
        assertTrue(clip.contains("data-action") && clip.contains("{{") && clip.contains("switch.ac") && clip.contains("light.turn_on"))
    }

    @Test
    fun c06_appearance() {
        try {
            App().use { app ->
                until("page", slow) { app.has("section.module") }
                val lightBackground = app.pageText("getComputedStyle(document.querySelector('section.module')).backgroundColor")
                val lightBars = WindowCompat.getInsetsController(resumed()!!.window, resumed()!!.window.decorView).isAppearanceLightStatusBars
                log("light: module background $lightBackground, light status bar icons $lightBars")
                app.shell("cmd uimode night yes")
                until("dark page", slow) { app.pageText("String(matchMedia('(prefers-color-scheme: dark)').matches)") == "true" }
                until("dark module", slow) { app.pageText("getComputedStyle(document.querySelector('section.module')).backgroundColor") != lightBackground }
                val darkBackground = app.pageText("getComputedStyle(document.querySelector('section.module')).backgroundColor")
                val activity = resumed()!!
                val darkBars = WindowCompat.getInsetsController(activity.window, activity.window.decorView).isAppearanceLightStatusBars
                val night = activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                log("dark: module background $darkBackground, light status bar icons $darkBars, night=${night == Configuration.UI_MODE_NIGHT_YES}")
                assertTrue(lightBars && !darkBars)
            }
        } finally {
            InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand("cmd uimode night no").close()
        }
        try {
            App().use { app ->
                until("page", slow) { app.has("section.module") }
                val before = app.pageText("String(document.querySelector('section.module').getBoundingClientRect().height)")!!.toDouble()
                app.settings()
                val section = By.text(str(R.string.settings_build))
                val textBefore = app.find(section, slow).visibleBounds.height()
                app.shell("settings put system font_scale 2.0")
                until("bigger settings text", slow) { app.find(section, slow).visibleBounds.height() > textBefore * 1.3 }
                log("settings text: $textBefore px, then ${app.find(section, slow).visibleBounds.height()} px")
                app.backToDashboard()
                until("bigger page text", slow) {
                    (app.pageText("String(document.querySelector('section.module').getBoundingClientRect().height)")?.toDouble() ?: 0.0) > before * 1.2
                }
                log("large text: settings title and page grow")
            }
        } finally {
            InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand("settings put system font_scale 1.0").close()
        }
        App().use { app ->
            val screens = mutableListOf<String>()
            fun audit(name: String) {
                SystemClock.sleep(2_000)
                val out = ByteArrayOutputStream()
                app.device.dumpWindowHierarchy(out)
                val unlabeled = unlabeledControls(out.toString())
                log("$name: unlabeled $unlabeled")
                screens += name
                assertTrue("$name has unlabeled controls: $unlabeled", unlabeled.isEmpty())
            }
            app.find(By.res("open-settings"), slow)
            audit("dashboard")
            app.settings()
            audit("settings")
            app.find(By.res("open-module"), slow).click()
            app.find(By.res("block"), slow)
            audit("modules")
            app.device.findObjects(By.res("block"))[0].click()
            app.find(By.res("code"), slow)
            audit("editor")
            app.device.pressBack()
            app.find(By.res("new-block"), slow)
            app.device.pressBack()
            app.openConnection()
            app.find(By.res("logout"), slow)
            audit("connection")
            log("a11y ok: $screens")
        }
    }

    /** Clickable or checkable app nodes without any text or description on them or below them. */
    private fun unlabeledControls(xml: String): List<String> {
        data class Node(val clazz: String, val pkg: String, val text: String, val desc: String, val res: String, val control: Boolean, val bounds: String, var labelBelow: Boolean = false)
        val parser = Xml.newPullParser()
        parser.setInput(xml.reader())
        val stack = ArrayDeque<Node>()
        val bad = mutableListOf<String>()
        var insideWeb = 0
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == XmlPullParser.START_TAG && parser.name == "node") {
                val a = { name: String -> parser.getAttributeValue(null, name).orEmpty() }
                val node = Node(a("class"), a("package"), a("text"), a("content-desc"), a("resource-id"),
                    a("clickable") == "true" || a("checkable") == "true", a("bounds"))
                if (node.clazz == "android.webkit.WebView") insideWeb++
                if (node.text.isNotBlank() || node.desc.isNotBlank()) stack.forEach { it.labelBelow = true }
                stack.addLast(node)
            } else if (parser.eventType == XmlPullParser.END_TAG && parser.name == "node") {
                val node = stack.removeLast()
                if (node.clazz == "android.webkit.WebView") insideWeb--
                val labelled = node.text.isNotBlank() || node.desc.isNotBlank() || node.labelBelow
                if (node.control && !labelled && insideWeb == 0 && node.pkg == context.packageName) {
                    bad += "${node.clazz} ${node.res} ${node.bounds}"
                }
            }
        }
        return bad
    }

    @Test
    fun c07_connection(): Unit = App().use { app ->
        app.settings()
        app.openConnection()
        app.find(By.res("internal-url"), slow).text = "http://10.0.2.99:8123"
        app.find(By.res("external-url"), slow).text = "http://example.com"
        app.find(By.text(str(R.string.connection_save)), slow).click()
        app.find(By.text(str(R.string.address_external_https)), slow)
        log("http outside refused")
        app.find(By.res("internal-url"), slow).text = ha.url.toString().removeSuffix("/")
        app.find(By.res("external-url"), slow).text = "https://balm-check.invalid"
        app.find(By.text(str(R.string.connection_save)), slow).click()
        app.find(By.text(str(R.string.addresses_saved)), slow)
        val server = app.graph.servers.server.value!!
        log("saved: internal=${server.internalUrl} external=${server.externalUrl} url=${server.url} home=${server.homeNetworks}")
        assertTrue("the login over http made this network home", server.homeNetworks.isNotEmpty())
        val connected = eventually("connected", slow) { app.graph.connection.status.value as? ConnectionStatus.Connected }
        log("connected through ${connected.baseUrl}")
        assertEquals(ha.url.host, connected.baseUrl.host)
        app.find(By.res("internal-url"), slow).text = ""
        app.find(By.res("external-url"), slow).text = ""
        app.find(By.text(str(R.string.connection_save)), slow).click()
        app.find(By.text(str(R.string.address_required)), slow)
        assertEquals(server.internalUrl, app.graph.servers.server.value?.internalUrl)
        log("both addresses empty refused, addresses kept")
        app.backToDashboard()

        // A network change: away and back.
        network(false)
        app.find(By.res("connection-hint"), slow)
        log("hint while offline")
        network(true)
        until("hint gone", slow) { !app.device.hasObject(By.res("connection-hint")) }
        val module = app.graph.library.add(BlockKind.MODULE, "Check live", """<p id="live">{{ switch.decorative_lights }}</p>""")
        until("module", slow) { app.has("#live") }
        flip(app, "after the network change")

        // Home Assistant restarts.
        rest.post("/api/services/homeassistant/restart", JsonObject(emptyMap()))
        eventually("disconnected", slow) { (app.graph.connection.status.value !is ConnectionStatus.Connected).takeIf { it } }
        eventually("reconnected", 300_000) { (app.graph.connection.status.value is ConnectionStatus.Connected).takeIf { it } }
        SystemClock.sleep(5_000)
        flip(app, "after the restart")

        // A long time in the background.
        app.device.pressHome()
        SystemClock.sleep(75_000)
        log("status after 75 s in the background: ${app.graph.connection.status.value}")
        val next = if (ha.state("switch.decorative_lights") == "on") "off" else "on"
        ha.call("switch.turn_$next", "switch.decorative_lights")
        app.shell("am start -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -f 0x10200000 -n ${context.packageName}/io.github.hazymorning.balm.MainActivity")
        val start = SystemClock.elapsedRealtime()
        until("state after the background", slow) { app.pageText("document.querySelector('#live')?.textContent ?? null") == next }
        log("after the background: $next shown ${SystemClock.elapsedRealtime() - start} ms after returning")
        app.graph.library.delete(module.id)
    }

    private fun flip(app: App, label: String) {
        val next = if (ha.state("switch.decorative_lights") == "on") "off" else "on"
        val start = SystemClock.elapsedRealtime()
        ha.call("switch.turn_$next", "switch.decorative_lights")
        until("live $label", slow) { app.pageText("document.querySelector('#live')?.textContent ?? null") == next }
        log("live $label in ${SystemClock.elapsedRealtime() - start} ms")
    }

    private fun network(on: Boolean) {
        val device = androidx.test.uiautomator.UiDevice.getInstance(instrumentation)
        val word = if (on) "enable" else "disable"
        for (command in listOf("cmd connectivity airplane-mode ${if (on) "disable" else "enable"}", "svc wifi $word", "svc data $word")) {
            device.executeShellCommand(command)
        }
        val connectivity = context.getSystemService(ConnectivityManager::class.java)
        until("network ${if (on) "back" else "gone"}", slow) { (connectivity.activeNetwork != null) == on }
    }

    @Test
    fun c08_logoutKeepsLibraryAndDiscovery() {
        val count = context.graph.library.library.value.blocks.size
        val nsd = context.getSystemService(NsdManager::class.java)
        val info = NsdServiceInfo().apply {
            serviceName = "Balm Check"
            serviceType = "_home-assistant._tcp"
            port = 8123
            setAttribute("location_name", "Check Home")
            setAttribute("internal_url", "http://homeassistant.local:8123")
            setAttribute("version", "2026.12.2")
        }
        val registered = java.util.concurrent.CountDownLatch(1)
        val registration = object : NsdManager.RegistrationListener {
            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) { log("nsd registration failed $errorCode") }
            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
            override fun onServiceRegistered(serviceInfo: NsdServiceInfo) {
                log("nsd registered ${serviceInfo.serviceName}")
                registered.countDown()
            }
            override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) = Unit
        }
        log("networks: " + instrumentation.uiAutomation.let { ui ->
            ByteArrayOutputStream().also { out ->
                android.os.ParcelFileDescriptor.AutoCloseInputStream(ui.executeShellCommand("cmd wifi status")).use { it.copyTo(out) }
            }.toString()
        })
        nsd.registerService(info, NsdManager.PROTOCOL_DNS_SD, registration)
        val late = NsdServiceInfo().apply {
            serviceName = "Balm Late"
            serviceType = "_home-assistant._tcp"
            port = 8123
            setAttribute("location_name", "Late Home")
        }
        val lateRegistration = object : NsdManager.RegistrationListener {
            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) { log("late registration failed $errorCode") }
            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
            override fun onServiceRegistered(serviceInfo: NsdServiceInfo) { log("late registered") }
            override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) = Unit
        }
        var lateRegistered = false
        var failure: Throwable? = null
        App().use { app ->
            try {
                assertTrue("the service was not registered", registered.await(60, TimeUnit.SECONDS))
                app.settings()
                app.openConnection()
                app.find(By.res("logout"), slow).click()
                val title = app.find(By.text(str(R.string.logout_title)), slow)
                val confirm = app.device.findObjects(By.text(str(R.string.connection_logout)))
                    .filter { it.visibleBounds.centerY() > title.visibleBounds.centerY() }
                    .minBy { it.visibleBounds.centerY() - title.visibleBounds.centerY() }
                confirm.click()
                app.find(By.res("server-address"), slow)
                assertEquals(count, app.graph.library.library.value.blocks.size)
                log("logout ok, library kept: $count")

                try {
                    app.find(By.textContains("Check Home"), slow)
                    log("found: " + app.device.findObjects(By.res("found-server")).size + " / " + app.device.findObject(By.textContains("Check Home"))?.text)
                    log("discovery ok")
                    nsd.registerService(late, NsdManager.PROTOCOL_DNS_SD, lateRegistration)
                    lateRegistered = true
                    app.find(By.textContains("Late Home"), slow)
                    log("found while searching: " + app.device.findObjects(By.res("found-server")).size)
                    val shown = app.find(By.text(Pattern.compile("http://[0-9.]+:8123")), slow).text
                    log("a found server shows $shown")
                    app.find(By.textContains("Check Home"), slow).click()
                    app.find(By.text(str(R.string.address_unreachable, shown.removePrefix("http://").substringBefore(':'))), slow)
                    log("a found server is checked at its address")
                } catch (e: Throwable) {
                    dumpLines("dumpsys servicediscovery")
                    dumpLines("ip addr")
                    throw e
                }

                app.find(By.res("server-address"), slow).text = "http://8.8.8.8:8123"
                app.find(By.res("connect"), slow).click()
                app.find(By.text(str(R.string.address_insecure)), slow)
                app.find(By.res("server-address"), slow).text = "http://10.0.2.2:9"
                app.find(By.res("connect"), slow).click()
                app.find(By.textContains("can’t be reached"), slow)
                log("address errors ok")
            } catch (e: Throwable) {
                failure = e
                throw e
            } finally {
                nsd.unregisterService(registration)
                if (lateRegistered) nsd.unregisterService(lateRegistration)
                try {
                    if (app.device.findObject(By.res("server-address")) != null) signInAgain(app)
                } catch (e: Throwable) {
                    if (failure == null) throw e
                    log("signing in again failed too: $e")
                }
            }
            assertEquals(count, app.graph.library.library.value.blocks.size)
            log("signed in again, library unchanged: $count")
        }
    }

    private fun signInAgain(app: App) {
        app.find(By.res("server-address"), slow).text = ha.url.toString().removeSuffix("/")
        app.find(By.res("connect"), slow).click()
        val fields = eventually("login form", slow) { app.device.findObjects(By.clazz("android.widget.EditText")).takeIf { it.size >= 2 } }
        fields[0].click()
        app.type(ha.username)
        app.device.findObjects(By.clazz("android.widget.EditText"))[1].click()
        app.type(ha.password)
        app.device.pressEnter()
        app.find(By.res("open-settings"), slow)
        until("modules again", slow) { app.has("section.module") }
    }

    private fun dumpLines(command: String) {
        val out = ByteArrayOutputStream()
        android.os.ParcelFileDescriptor.AutoCloseInputStream(instrumentation.uiAutomation.executeShellCommand(command)).use { it.copyTo(out) }
        out.toString().lineSequence().forEach { Log.i("BalmCheck", "$command | $it") }
    }

    /** Home Assistant's REST API with a login of its own. */
    private inner class Rest {
        private val http = OkHttpClient.Builder().readTimeout(60, TimeUnit.SECONDS).build()
        private val token by lazy {
            val clientId = ha.url.toString()
            val flow = postRaw("/auth/login_flow", buildJsonObject {
                put("client_id", clientId)
                put("handler", buildJsonArray { add(JsonPrimitive("homeassistant")); add(JsonNull) })
                put("redirect_uri", "$clientId?auth_callback=1")
            }, null)
            val done = postRaw("/auth/login_flow/${flow.getValue("flow_id").jsonPrimitive.content}", buildJsonObject {
                put("username", ha.username); put("password", ha.password); put("client_id", clientId)
            }, null)
            val form = FormBody.Builder().add("grant_type", "authorization_code")
                .add("code", done.getValue("result").jsonPrimitive.content).add("client_id", clientId).build()
            val request = Request.Builder().url(ha.url.newBuilder().encodedPath("/auth/token").build()).post(form).build()
            http.newCall(request).execute().use { HaJson.parseToJsonElement(it.body.string()).jsonObject }
                .getValue("access_token").jsonPrimitive.content
        }

        fun post(path: String, body: JsonObject) = postRaw(path, body, token)

        private fun postRaw(path: String, body: JsonObject, bearer: String?): JsonObject {
            val builder = Request.Builder().url(ha.url.newBuilder().encodedPath(path).build())
                .post(body.toString().toRequestBody("application/json".toMediaType()))
            if (bearer != null) builder.header("Authorization", "Bearer $bearer")
            return http.newCall(builder.build()).execute().use { response ->
                val text = response.body.string()
                check(response.isSuccessful) { "$path: HTTP ${response.code} $text" }
                HaJson.parseToJsonElement(text) as? JsonObject ?: JsonObject(emptyMap())
            }
        }
    }
}

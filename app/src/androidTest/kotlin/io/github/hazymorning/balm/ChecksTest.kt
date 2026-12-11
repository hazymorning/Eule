package io.github.hazymorning.balm

import android.app.LocaleManager
import android.os.LocaleList
import android.os.SystemClock
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import io.github.hazymorning.balm.data.BlockKind
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters

// One-off checks on an emulator of the third draft's changes; they leave the repository once they ran.
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class ChecksTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val ha = HomeAssistant()
    private val slow = 120_000L

    private fun log(text: String) {
        Log.i("BalmCheck", text)
    }

    private fun App.background() = pageText("getComputedStyle(document.body).backgroundColor")

    private fun App.backToDashboard() {
        repeat(6) {
            if (!device.hasObject(By.res("open-settings"))) {
                device.pressBack()
                SystemClock.sleep(600)
            }
        }
        find(By.res("open-settings"), slow)
    }

    @Test
    fun c21_lightDarkAndLanguage(): Unit = App().use { app ->
        until("the dashboard", slow) { app.has(".board") }
        log("page background at the start: ${app.background()}")
        for ((choice, expected) in listOf(R.string.choice_dark to "rgb(19, 19, 20)", R.string.choice_light to "rgb(255, 255, 255)")) {
            app.openSettings()
            app.find(By.text(context.getString(choice)), slow).click()
            // The activity comes back in the chosen look, on the settings.
            app.find(By.res("theme"), slow)
            app.backToDashboard()
            until("the page in ${context.getString(choice)}", slow) { app.background() == expected }
            log("${context.getString(choice)}: page ${app.background()}, theme ${context.graph.settings.settings.value.theme}")
        }
        app.openSettings()
        app.find(By.text(context.getString(R.string.choice_system)), slow).click()
        app.find(By.res("theme"), slow)
        log("theme back to ${context.graph.settings.settings.value.theme}")

        // German, then back: the system keeps the app's language from Android 13. A tap while the activity comes
        // back in the new language reaches no window, so each is repeated until the language shows.
        for ((label, title) in listOf(context.getString(R.string.language_german) to "Einstellungen", context.getString(R.string.language_english) to "Settings")) {
            eventually("the settings in $label", slow) {
                app.device.waitForIdle()
                app.device.findObject(By.text(label))?.click()
                app.device.wait(androidx.test.uiautomator.Until.findObject(By.text(title)), 5_000)
            }
            log("$label: the settings say $title")
        }
        val locales = context.getSystemService(LocaleManager::class.java)
        locales.applicationLocales = LocaleList.getEmptyLocaleList()
    }

    @Test
    fun c22_editTheDashboardInPlace(): Unit = App().use { app ->
        until("the dashboard", slow) { app.has(".board .tile.light") }
        app.openSettings()
        app.find(By.res("edit-dashboard"), slow).click()
        app.find(By.res("edit-done"), slow)
        until("frames over the modules", slow) { app.has("#balm-edit .balm-frame") }
        val counts = app.page(
            "[document.querySelectorAll('#balm-edit .balm-frame:not([hidden])').length, " +
                "document.querySelectorAll('.board > [data-module]').length]",
        ).jsonArray.map { it.jsonPrimitive.content }
        log("frames ${counts[0]} for ${counts[1]} modules")

        val library = app.graph.library
        val target = app.pageText("document.querySelector('.board > [data-module]:has(.tile.light)').id.replace('module-', '')")!!
        val name = library.library.value[target]!!.name
        app.tap("#module-$target")
        app.find(By.res("module-hide"), slow)
        log("tap on the frame of $name opened its sheet")
        app.find(By.res("module-hide")).click()
        until("$name hidden", slow) { library.library.value[target]?.enabled == false && !app.has("#module-$target") }
        log("$name hidden; the page has no #module-$target")
        app.find(By.text(context.getString(R.string.action_undo)), slow).click()
        until("$name back", slow) { library.library.value[target]?.enabled == true && app.has("#module-$target") }
        log("undo brought $name back")

        val enabled = { library.library.value.enabled(BlockKind.MODULE).map { it.id } }
        val before = enabled().indexOf(target)
        until("the frame of $name again", slow) { app.has("#balm-edit [data-frame='$target']") }
        app.tap("#module-$target")
        app.find(By.res("module-down"), slow).click()
        until("$name one further down", slow) { enabled().indexOf(target) == before + 1 }
        log("moved down: $before -> ${enabled().indexOf(target)}, the sheet still open: ${app.device.hasObject(By.res("module-down"))}")
        until("the moved module chosen on the rebuilt page", slow) {
            app.has("#balm-edit [data-frame='$target'].balm-selected")
        }
        app.device.pressBack()
        app.find(By.res("edit-done"), slow).click()
        until("the frames gone", slow) { !app.has("#balm-edit") }
        log("done: no frames left")
    }

    @Test
    fun c23_addACardFromTheList(): Unit = App().use { app ->
        until("the dashboard", slow) { app.has(".board") }
        val library = app.graph.library
        val before = library.library.value.of(BlockKind.MODULE).map { it.id }.toSet()
        app.openSettings()
        app.find(By.res("edit-dashboard"), slow).click()
        app.find(By.res("add-card"), slow).click()
        app.find(By.res("card-light"), slow).click()
        app.find(By.res("card-search"), slow).text = "kitchen"
        // The list filters with the next frame; a tap before it would land where the row was.
        until("the list filtered", slow) { !app.device.hasObject(By.res("card-entity-light.bed_light")) }
        app.device.waitForIdle()
        app.find(By.res("card-entity-light.kitchen_lights"), slow).click()
        val added = eventually("the new module", slow) {
            library.library.value.of(BlockKind.MODULE).firstOrNull { it.id !in before }
        }
        log("added ${added.name}: ${added.content.lines().first()}")
        assertTrue(added.content.contains("data-entity=\"light.kitchen_lights\""))
        app.find(By.res("module-hide"), slow)
        until("the new card on the page, chosen", slow) { app.has("#balm-edit [data-frame='${added.id}'].balm-selected") }
        // The page glides to it.
        SystemClock.sleep(1500)
        val view = app.page(
            "(() => { const b = document.getElementById('module-${added.id}').getBoundingClientRect(); " +
                "return [Math.round(b.top), Math.round(b.bottom), innerHeight]; })()",
        ).jsonArray.map { it.jsonPrimitive.content }
        log("the new card lies at ${view[0]}..${view[1]} of ${view[2]}, above the sheet")
        assertTrue("the new card in sight above the sheet", view[0].toInt() >= 0 && view[1].toInt() <= view[2].toInt() * 0.6)
        app.device.pressBack()
        app.find(By.res("edit-done"), slow).click()
    }

    @Test
    fun c24_lightTilesFollowTheFinger(): Unit = App().use { app ->
        val tile = ".board > .module > .tile.light[data-sheet]"
        until("a light tile", slow) { app.has(tile) }
        val light = app.pageText("document.querySelector('$tile').dataset.entity")!!
        runBlocking {
            app.graph.connection.callService(
                "light", "turn_on", buildJsonObject { put("brightness", 60) }, buildJsonObject { put("entity_id", light) }, false,
            )
        }
        until("$light at 60", slow) { brightness(light) == 60.0 }
        until("the tile at 60") { app.pageText("document.querySelector('$tile .fill').getAttribute('style')")!!.contains("60") }
        val box = app.bounds(tile)
        val y = box.centerY()
        app.device.swipe(box.left + box.width() / 5, y, box.right - box.width() / 10, y, 40)
        until("$light brighter", 20_000) { (brightness(light) ?: 0.0) > 200 }
        log("a swipe across the tile took $light from 60 to ${brightness(light)}")

        val state = ha.state(light)
        val hold = app.bounds(tile)
        app.device.swipe(hold.centerX(), hold.centerY(), hold.centerX(), hold.centerY(), 200)
        val sheet = app.pageText("document.querySelector('$tile').dataset.sheet")!!
        until("the sheet open after a hold", 10_000) { app.pageText("String(document.getElementById('$sheet').matches(':popover-open'))") == "true" }
        SystemClock.sleep(1500)
        assertEquals("a hold does not switch", state, ha.state(light))
        log("a hold opened #$sheet and left $light $state")

        val pill = app.bounds("#$sheet .pill")
        app.device.swipe(pill.centerX(), pill.top + pill.height() / 10, pill.centerX(), pill.bottom - pill.height() / 4, 40)
        until("$light dimmed from the sheet", 20_000) { (brightness(light) ?: 255.0) < 120 }
        log("a drag down the sheet's slider took $light to ${brightness(light)}")
        if (app.has("#$sheet .swatch")) {
            app.tap("#$sheet .swatch")
            until("$light warm", 20_000) {
                (ha.entity(light).getValue("attributes").jsonObject["color_temp_kelvin"]?.jsonPrimitive?.doubleOrNull ?: 0.0) in 2600.0..2800.0
            }
            log("the warm swatch set ${ha.entity(light).getValue("attributes").jsonObject["color_temp_kelvin"]} K")
        }
    }

    @Test
    fun c25_theLayoutOnTheDevice(): Unit = App().use { app ->
        until("the examples", slow) { app.has(".dock") && app.has(".chips") }
        val layout = app.page(LAYOUT).jsonArray.map { it.jsonPrimitive.content }
        layout.forEach { log("layout $it") }
        assertTrue("layout problems: $layout", layout.none { it.startsWith("problem") })
    }

    @Test
    fun c26_aSwitchDoesNotFlash(): Unit = App().use { app ->
        val tile = "button.tile.toggle[data-entity^='switch.']"
        until("a switch tile", slow) { app.has(tile) }
        val id = app.pageText("document.querySelector(\"$tile\").dataset.entity")!!
        val before = ha.state(id)
        app.page(
            "(() => { const e = document.querySelector(\"$tile\"); window.flips = [e.dataset.state]; window.flipStart = 0; " +
                "new MutationObserver(() => { const s = e.dataset.state; if (s !== window.flips[window.flips.length - 1]) " +
                "window.flips.push(s); }).observe(e, { attributes: true, attributeFilter: ['data-state'] }); return 0; })()",
        )
        app.tap(tile)
        until("$id switched in Home Assistant", 20_000) { ha.state(id) != before }
        SystemClock.sleep(4000)
        val flips = app.page("window.flips").jsonArray.map { it.jsonPrimitive.content }
        log("data-state of $id went ${flips.joinToString(" -> ")}")
        assertEquals(listOf(before, ha.state(id)), flips)
    }

    @Test
    fun c27_theBackKeyClosesASheet(): Unit = App().use { app ->
        until("the chips", slow) { app.has(".chip.lighting") }
        app.tap(".chip.lighting")
        until("the lighting sheet open", 10_000) { app.pageText("String(document.getElementById('sheet-lighting').matches(':popover-open'))") == "true" }
        app.device.pressBack()
        until("the sheet closed", 10_000) { app.pageText("String(document.getElementById('sheet-lighting').matches(':popover-open'))") == "false" }
        assertTrue("still on the dashboard", app.device.hasObject(By.res("open-settings")))
        log("back closed the sheet and left the app on the dashboard")
    }

    private fun brightness(light: String): Double? =
        (ha.entity(light).getValue("attributes") as? JsonObject)?.get("brightness")?.let { (it as? JsonPrimitive)?.doubleOrNull }

    private companion object {
        val LAYOUT = """(() => {
            const out = [];
            const rect = (e) => e.getBoundingClientRect();
            const bg = (e) => getComputedStyle(e).backgroundColor;
            for (const icon of document.querySelectorAll('.board .icon')) {
                if (icon.offsetParent === null || icon.closest('[popover]')) continue;
                const r = rect(icon);
                if (Math.abs(r.width - r.height) > 0.5) out.push('problem: icon not square ' + icon.className + ' ' + r.width + 'x' + r.height);
                const parent = icon.parentElement;
                if (!parent.matches('.play, .skip, .step, .close, .indicator, .tile, .chip, button.tile') && bg(parent) !== 'rgba(0, 0, 0, 0)') {
                    out.push('problem: icon on a background ' + parent.className);
                }
            }
            const modules = [...document.querySelectorAll('.board > .module')].filter((m) => getComputedStyle(m).display !== 'contents' && rect(m).height > 0);
            for (let i = 0; i < modules.length; i++) for (let j = i + 1; j < modules.length; j++) {
                const a = rect(modules[i]), b = rect(modules[j]);
                if (a.left < b.right - 0.5 && b.left < a.right - 0.5 && a.top < b.bottom - 0.5 && b.top < a.bottom - 0.5) out.push('problem: overlap ' + modules[i].dataset.module + ' / ' + modules[j].dataset.module);
            }
            const tiles = [...document.querySelectorAll('.board > .module > .tile')].map(rect);
            let gap = Infinity;
            for (const a of tiles) for (const b of tiles) {
                if (Math.abs(a.top - b.top) < 1 && b.left > a.right) gap = Math.min(gap, b.left - a.right);
                if (Math.abs(a.left - b.left) < 1 && b.top > a.bottom) gap = Math.min(gap, b.top - a.bottom);
            }
            if (gap < 11.5) out.push('problem: tiles only ' + gap + ' px apart');
            for (const module of modules) {
                const m = rect(module);
                for (const e of module.querySelectorAll('*')) {
                    if (e.closest('[popover]') || e.closest('.chips')) continue;
                    const b = rect(e);
                    if (b.width && (b.left < m.left - 0.5 || b.right > m.right + 0.5)) out.push('problem: overflow in ' + module.dataset.module);
                }
            }
            out.push('tiles ' + tiles.length + ', gap ' + gap + ', heights ' + [...new Set(tiles.map((t) => Math.round(t.height)))].join('/'));
            out.push('width ' + innerWidth + ', scroll width ' + document.documentElement.scrollWidth + ', page ' + bg(document.body));
            return out;
        })()"""
    }
}

package io.github.hazymorning.balm

import android.util.Log
import android.view.ContextThemeWrapper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import io.github.hazymorning.balm.data.BlockKind
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters

// One-off checks on an emulator of the second draft's changes; they leave the repository once they ran.
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class ChecksTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val ha = HomeAssistant()
    private val slow = 120_000L

    private fun log(text: String) { Log.i("BalmCheck", text) }

    @Test
    fun c11_settingsBehindTheDashboard(): Unit = App().use { app ->
        until("the dashboard", slow) { app.has(".board") }
        app.find(By.res("settings-hint"), slow)
        log("hint shown before the band was used")
        val closed = app.find(By.res("open-settings")).visibleBounds.height()
        // Away from the page's top a pull scrolls the page and leaves the band closed.
        app.page("scrollTo(0, document.documentElement.scrollHeight); 0")
        until("scrolled down") { app.pageText("String(scrollY > 200)") == "true" }
        val before = app.pageText("String(scrollY)")!!.toDouble()
        val x = app.device.displayWidth / 2
        app.device.swipe(x, app.device.displayHeight / 3, x, app.device.displayHeight / 2, 30)
        until("the page scrolled up") { app.pageText("String(scrollY)")!!.toDouble() < before }
        assertEquals(closed, app.find(By.res("open-settings")).visibleBounds.height())
        log("a pull lower down scrolls the page; band stays at $closed px")
        app.openSettings()
        val open = app.find(By.res("open-module"), slow)
        log("band opened the settings: $open")
        app.device.pressBack()
        until("back on the dashboard", slow) { app.device.hasObject(By.res("open-settings")) }
        until("the hint gone") { !app.device.hasObject(By.res("settings-hint")) }
        log("hint gone after the band was used")
    }

    @Test
    fun c13_theExampleDashboardsBlocks(): Unit = App().use { app ->
        until("the examples", slow) { app.has(".dock") && app.has(".media") && app.has(".level.light") }
        val layout = app.page(LAYOUT).jsonArray.map { it.jsonPrimitive.content }
        layout.forEach { log("layout $it") }
        assertTrue("layout problems: $layout", layout.none { it.startsWith("problem") })

        // The menu leads to its section, as far up as the page reaches.
        app.page("scrollTo(0, 0); 0")
        app.tap(".dock a[href='#media']")
        until("the media section in view and marked", 10_000) {
            app.pageText(
                "(() => { const header = document.getElementById('media').getBoundingClientRect(); " +
                    "const dock = document.querySelector('.dock').getBoundingClientRect(); " +
                    "return String(scrollY > 0 && header.top >= 0 && header.bottom <= dock.top && " +
                    "document.querySelector(\".dock a[href='#media']\").getAttribute('aria-current') === 'true'); })()",
            ) == "true"
        }
        log("menu scrolled to media (scrollY ${app.pageText("String(scrollY)")}) and marked it")

        // The light's power button switches it.
        val light = app.pageText("document.querySelector('.level.light').dataset.entity")!!
        val before = ha.state(light)
        app.tap(".level.light .power")
        until("$light switched", 20_000) { ha.state(light) != before }
        log("power button switched $light from $before to ${ha.state(light)}")

        // The player plays and pauses from its card.
        val player = app.pageText("document.querySelector('.media').dataset.entity")!!
        val playing = ha.state(player)
        app.tap(".media .play")
        until("$player out of $playing", 20_000) { ha.state(player) != playing }
        log("play button took $player from $playing to ${ha.state(player)}")

        // The readings tile opens its sheet at the bottom.
        app.tap("[popovertarget='sheet-readings']")
        until("the sheet open", 10_000) { app.pageText("String(document.getElementById('sheet-readings').matches(':popover-open'))") == "true" }
        val gap = app.pageText("String(Math.round(innerHeight - document.getElementById('sheet-readings').getBoundingClientRect().bottom))")
        log("sheet open, $gap px above the bottom")
        assertEquals("0", gap)
    }

    @Test
    fun c14_theExampleDashboardCanBeUsedAgain(): Unit = App().use { app ->
        val library = app.graph.library
        library.add(BlockKind.MODULE, "Own", """<p id="own">mine</p>""")
        val before = library.library.value.blocks
        app.openSettings()
        // The settings list may still glide after a scroll; the tap is repeated until the question shows.
        eventually("the question about the examples", slow) {
            app.device.findObject(By.res("confirm-examples")) ?: run {
                val row = app.device.findObject(By.res("use-examples"))
                if (row == null) {
                    app.device.findObject(By.scrollable(true))?.scroll(androidx.test.uiautomator.Direction.DOWN, 1f)
                } else {
                    app.device.waitForIdle()
                    row.click()
                }
                app.device.wait(Until.findObject(By.res("confirm-examples")), 3_000)
            }
        }.click()
        until("the examples in place", slow) { library.library.value.blocks.size > before.size }
        val after = library.library.value.blocks
        assertTrue("the earlier blocks stay, switched off", before.all { old -> after.any { it.id == old.id && !it.enabled } })
        log("examples in place: ${after.count { it.enabled }} on, ${after.count { !it.enabled }} switched off")
        app.find(By.text(context.getString(R.string.action_undo)), slow).click()
        until("undone", slow) { library.library.value.blocks == before }
        log("undo brought the library back")
    }

    @Test
    fun c15_theStartShowsNoLogo() {
        val theme = ContextThemeWrapper(context, R.style.Theme_Balm).theme
        val values = theme.obtainStyledAttributes(intArrayOf(android.R.attr.windowSplashScreenAnimatedIcon))
        val icon = values.getResourceId(0, 0)
        values.recycle()
        log("start icon: ${context.resources.getResourceEntryName(icon)}")
        assertEquals(R.drawable.splash_blank, icon)
    }

    private companion object {
        // Every tile half a row and every card a whole one, nothing wider than the page, gaps of at least 12 px,
        // names inside their tiles, and the last block above the menu bar once scrolled to the end.
        const val LAYOUT = """(() => {
            const out = [];
            const board = document.querySelector('.board').getBoundingClientRect();
            const inner = board.width - 36;
            for (const tile of document.querySelectorAll('.tile')) {
                const box = tile.getBoundingClientRect();
                out.push('tile ' + Math.round(box.width) + 'x' + Math.round(box.height));
                if (Math.abs(box.width - (inner - 14) / 2) > 2) out.push('problem: tile width ' + box.width);
                if (box.height < 120) out.push('problem: tile height ' + box.height);
                const name = tile.querySelector('.name');
                if (name && name.getBoundingClientRect().right > box.right - 12) out.push('problem: name leaves its tile');
            }
            for (const card of document.querySelectorAll('.card')) {
                const box = card.getBoundingClientRect();
                out.push(card.className + ' ' + Math.round(box.width) + 'x' + Math.round(box.height));
                if (Math.abs(box.width - inner) > 2) out.push('problem: card width ' + box.width);
            }
            for (const element of document.querySelectorAll('.board *')) {
                const box = element.getBoundingClientRect();
                if (box.width > 0 && (box.right > innerWidth + 1 || box.left < -1)) out.push('problem: wider than the page: ' + element.className);
            }
            const modules = Array.from(document.querySelectorAll('.board > .module')).filter((m) => getComputedStyle(m).display !== 'contents' && m.getBoundingClientRect().height > 0);
            for (let i = 1; i < modules.length; i++) {
                const a = modules[i - 1].getBoundingClientRect();
                const b = modules[i].getBoundingClientRect();
                if (b.top >= a.bottom - 1 && b.top - a.bottom < 12) out.push('problem: rows ' + (b.top - a.bottom) + ' px apart');
                if (Math.abs(b.top - a.top) < 1 && b.left - a.right < 12) out.push('problem: columns ' + (b.left - a.right) + ' px apart');
            }
            scrollTo(0, document.documentElement.scrollHeight);
            const dock = document.querySelector('.dock').getBoundingClientRect();
            const last = modules[modules.length - 1].getBoundingClientRect();
            out.push('dock ' + Math.round(dock.top) + '..' + Math.round(dock.bottom) + ' of ' + innerHeight + ', last block ends ' + Math.round(last.bottom));
            if (Math.abs(dock.bottom - innerHeight) > 1) out.push('problem: dock not at the bottom');
            if (last.bottom > dock.top - 12) out.push('problem: last block under the dock');
            scrollTo(0, 0);
            return out;
        })()"""
    }
}

package io.github.hazymorning.balm

import android.os.SystemClock
import android.util.Log
import android.view.InputDevice
import android.view.MotionEvent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import io.github.hazymorning.balm.data.BlockKind
import io.github.hazymorning.balm.data.FontAdded
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertTrue
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters
import java.io.File

// One-off checks on an emulator of the fourth draft's changes; they leave the repository once they ran.
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class ChecksTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val slow = 120_000L

    private fun log(text: String) {
        Log.i("BalmCheck", text)
    }

    private fun App.hash() = pageText("location.hash").orEmpty()

    private fun App.shown(): List<String> =
        page("Array.from(document.querySelectorAll('.board > [data-module]:not([hidden])'), (s) => s.dataset.module)")
            .jsonArray.map { it.jsonPrimitive.content }

    /** A finger held still, then moved, then lifted, as a person drags a card. */
    private fun holdAndDrag(x1: Int, y1: Int, x2: Int, y2: Int) {
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val down = SystemClock.uptimeMillis()
        fun send(action: Int, x: Int, y: Int) {
            val event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, x.toFloat(), y.toFloat(), 0)
            event.source = InputDevice.SOURCE_TOUCHSCREEN
            automation.injectInputEvent(event, true)
            event.recycle()
        }
        send(MotionEvent.ACTION_DOWN, x1, y1)
        SystemClock.sleep(800)
        val steps = 40
        for (step in 1..steps) {
            send(MotionEvent.ACTION_MOVE, x1 + (x2 - x1) * step / steps, y1 + (y2 - y1) * step / steps)
            SystemClock.sleep(20)
        }
        SystemClock.sleep(300)
        send(MotionEvent.ACTION_UP, x2, y2)
    }

    @Test
    fun c31_viewsAndTheBackKey(): Unit = App().use { app ->
        until("the chips", slow) { app.has(".chip[data-view-link='lighting']") }
        log("first view: ${app.shown().take(8)}")
        app.tap(".chip[data-view-link='lighting']")
        until("the lighting view", 10_000) { app.hash() == "#lighting" }
        log("lighting view: ${app.shown()}")
        app.device.pressBack()
        until("back on the first view", 10_000) { app.hash().length <= 1 }
        assertTrue("still in the app", app.device.hasObject(By.res("open-settings")))
        log("back took the page to its first view and left the app open")
        val title = app.bounds(".home-header")
        app.device.swipe(title.right - 60, title.centerY(), title.left + 60, title.centerY(), 20)
        until("the next view after a swipe", 10_000) { app.hash() == "#devices" }
        log("a swipe to the left showed: ${app.shown().take(10)}")
        app.device.pressBack()
        until("back again", 10_000) { app.hash().length <= 1 }
    }

    @Test
    fun c32_dragCardsAndDropOneOnTheBin(): Unit = App().use { app ->
        until("the dashboard", slow) { app.has(".board .tile") }
        // Right after its start the emulator takes seconds for one touch; the first pull waits until it is calm.
        app.device.waitForIdle()
        SystemClock.sleep(3000)
        val hint = app.device.findObject(By.res("settings-hint"))
        if (hint != null) hint.click() else app.openSettings()
        app.find(By.res("edit-dashboard"), slow).click()
        app.find(By.res("edit-done"), slow)
        until("frames over the cards", slow) { app.has("#balm-edit .balm-frame") }
        val library = app.graph.library
        val order = { library.library.value.enabled(BlockKind.MODULE).map { it.id } }
        val before = order()
        val tiles = app.page(
            "Array.from(document.querySelectorAll('.board > [data-module]:not([hidden])')).filter((s) => s.querySelector(':scope > .tile')).slice(0, 3).map((s) => s.id)",
        ).jsonArray.map { it.jsonPrimitive.content }
        // A page that stays the same document keeps this mark; a reload would lose it.
        app.page("window.balmKept = 1; 0")
        val from = app.bounds("#${tiles[1]}")
        val to = app.bounds("#${tiles[0]}")
        holdAndDrag(from.centerX(), from.centerY(), to.left + to.width() / 5, to.centerY())
        val moved = tiles[1].removePrefix("module-")
        until("the second card first", 20_000) { order().indexOf(moved) < order().indexOf(tiles[0].removePrefix("module-")) }
        log("dragged ${library.library.value[moved]?.name} before ${library.library.value[tiles[0].removePrefix("module-")]?.name}")
        SystemClock.sleep(1500)
        log("the page after the drop: ${app.shown().take(6)}, not reloaded: ${app.pageText("String(window.balmKept === 1)")}")

        val gone = tiles[2]
        val card = app.bounds("#$gone")
        val bottom = app.device.displayHeight - 80
        holdAndDrag(card.centerX(), card.centerY(), card.centerX(), bottom)
        val id = gone.removePrefix("module-")
        until("the card dropped on the bin gone", 20_000) { library.library.value[id] == null }
        log("dropped on the bin: $id is gone")
        app.find(By.text(context.getString(R.string.action_undo)), slow).click()
        until("the card back", 20_000) { library.library.value[id] != null }
        log("undo brought it back; order changed from ${before.size} modules, now ${order().size}")
        app.find(By.res("edit-done")).click()
    }

    @Test
    fun c33_aFontFromThePhoneOnThePage(): Unit = App().use { app ->
        until("the dashboard", slow) { app.has(".board .tile") }
        val file = File("/system/fonts").listFiles().orEmpty().filter { it.name.endsWith(".ttf") }
            .sortedBy { if (it.name.startsWith("NotoSerif-Regular")) 0 else 1 }.first()
        val added = app.graph.fonts.add(file.readBytes(), file.name)
        val font = (added as? FontAdded.New)?.font ?: (added as FontAdded.Known).font
        log("added ${file.name} as ${font.family} ${font.weight} italic=${font.italic}")
        app.graph.settings.update { it.copy(dashboardFont = font.family) }
        until("the dashboard in ${font.family}", slow) {
            app.pageText("getComputedStyle(document.documentElement).getPropertyValue('--balm-font').trim()") == "\"${font.family}\""
        }
        app.page("document.fonts.load('16px \"${font.family}\"'); 0")
        until("the font loaded from the phone", 20_000) {
            app.pageText("Array.from(document.fonts).filter((f) => f.family.replace(/\"/g, '') === '${font.family}').map((f) => f.status).join()") == "loaded"
        }
        log("the page loaded ${font.family}; a tile is in ${app.pageText("getComputedStyle(document.querySelector('.tile .name')).fontFamily")}")
        app.openSettings()
        app.find(By.res("open-fonts"), slow).click()
        app.find(By.text(font.family), slow)
        log("the fonts screen lists ${font.family}")
        app.graph.settings.update { it.copy(dashboardFont = null) }
        app.graph.fonts.delete(font.id)
    }
}

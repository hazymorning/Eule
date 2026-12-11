package io.github.hazymorning.balm

import android.os.SystemClock
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import org.junit.Assert.assertTrue
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters

// One-off checks on an emulator of the fifth draft's changes; they leave the repository once they ran.
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class ChecksTest {
    private val slow = 120_000L

    private fun log(text: String) {
        Log.i("BalmCheck", text)
    }

    @Test
    fun c41_theSettingsAtTheEndOfTheDashboard(): Unit = App().use { app ->
        until("the dashboard", slow) { app.has(".board .tile") }
        assertTrue("no band at the top any more", !app.shows(By.res("open-settings")))
        val end = app.pageText("String(document.querySelector('[data-balm-settings]').getBoundingClientRect().top > innerHeight)")
        log("the way into the settings lies below the screen at first: $end")
        app.tap("[data-balm-settings]")
        app.find(By.res("open-appearance"))
        log("a tap at the end of the dashboard opened the settings: ${listOf("edit-dashboard", "open-module", "open-appearance", "open-backup", "open-templates", "open-connection").filter { app.shows(By.res(it)) }}")
    }

    @Test
    fun c42_theSettingsPagesAndTheMandala(): Unit = App().use { app ->
        until("the dashboard", slow) { app.has(".board .tile") }
        app.openSettings()
        for ((page, parts) in listOf(
            "open-appearance" to listOf("theme", "language", "open-fonts"),
            "open-backup" to listOf("export-backup", "import-file"),
            "open-templates" to listOf("use-examples", "copy-template"),
        )) {
            app.find(By.res(page)).click()
            parts.forEach { app.find(By.res(it)) }
            log("$page shows ${parts.joinToString()}")
            app.device.pressBack()
            app.find(By.res("open-appearance"))
        }
        app.device.findObject(By.scrollable(true))?.scroll(Direction.DOWN, 3f)
        val mark = app.find(By.desc("Balm"))
        log("at the end of the settings: the app's mark, ${mark.visibleBounds.width()} by ${mark.visibleBounds.height()} pixels")
    }

    @Test
    fun c43_aToastGoesWithASwipeOrAfterItsTime(): Unit = App().use { app ->
        until("the dashboard", slow) { app.has(".board .tile") }
        app.openSettings()
        app.find(By.res("open-templates")).click()
        fun load() {
            app.find(By.res("use-examples")).click()
            app.find(By.res("confirm-examples")).click()
        }
        load()
        app.find(By.text("Undo"))
        val box = app.find(By.res("toast")).visibleBounds
        log("a toast with its action: $box")
        // A finger across most of its width, as a person sends a toast off; slow enough that its speed does not decide.
        app.device.swipe(box.left + box.width() / 5, box.centerY(), box.right - 8, box.centerY(), 40)
        val swiped = SystemClock.uptimeMillis()
        until("the toast gone after the swipe", 3_000) { !app.shows(By.text("Undo")) }
        log("swiped away, gone after ${SystemClock.uptimeMillis() - swiped} ms")
        load()
        val shown = SystemClock.uptimeMillis()
        app.find(By.text("Undo"))
        SystemClock.sleep(5_000)
        assertTrue("still there after five seconds", app.shows(By.text("Undo")))
        until("the toast gone after its time", 8_000) { !app.shows(By.text("Undo")) }
        log("left alone, it stayed and went after ${SystemClock.uptimeMillis() - shown} ms")
    }
}

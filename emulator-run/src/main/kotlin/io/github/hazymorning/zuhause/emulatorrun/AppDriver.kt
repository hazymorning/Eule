package io.github.hazymorning.zuhause.emulatorrun

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import java.io.File

/**
 * The release app on the emulator's screen, found by its test tags: waits that leave a screenshot when they fail, the
 * screen's list scrolled, and numbered screenshots `<scenario>_<n>_<name>.png`.
 */
internal class AppDriver(private val scenario: String) {
    val device: UiDevice = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
    private var step = 0

    /** The first match of [selector]; a wait in vain takes a screenshot, so the last one shows where it stopped. */
    fun await(selector: BySelector, timeout: Long = WAIT): UiObject2 =
        device.wait(Until.findObject(selector), timeout) ?: run {
            shot("missing")
            error("Nothing matching $selector appeared within $timeout ms.")
        }

    /** A screenshot once the screen has settled, so a transition or a sheet's rise is over. */
    fun shot(name: String) {
        device.waitForIdle()
        Thread.sleep(SETTLE)
        step++
        val file = File(outputDirectory(), "${scenario}_${step}_$name.png")
        check(device.takeScreenshot(file)) { "No screenshot at $file." }
    }

    /** The screen's list: the tallest scrollable, since Home's rooms carousel scrolls too, sideways. */
    fun screenList(): UiObject2? = device.findObjects(By.scrollable(true)).maxByOrNull { it.visibleBounds.height() }

    /** A control scrolled into view, down and then up: a lazy list composes only what it shows. */
    fun scrolledTo(selector: BySelector): UiObject2 {
        device.wait(Until.findObject(selector), FIND_WAIT)?.let { return it }
        val list = screenList()
        return list?.scrollUntil(Direction.DOWN, Until.findObject(selector))
            ?: list?.scrollUntil(Direction.UP, Until.findObject(selector))
            ?: await(selector)
    }

    /**
     * Home's settings button with Home at its very top: the list scrolls under the status bar, which takes a tap on
     * anything below it.
     */
    fun homeTop(): UiObject2 {
        // A room or a sheet that is still closing must not be taken for Home's list.
        device.waitForIdle()
        var flings = 0
        while (flings < MAX_FLINGS && flungUp()) flings++
        return await(By.res(AppTags.HOME_SETTINGS))
    }

    // One fling up on the screen's list, found again each time: a screen that closes replaces it. True while it can
    // still scroll, or when the list went away under the fling.
    private fun flungUp(): Boolean =
        try {
            screenList()?.fling(Direction.UP) == true
        } catch (_: StaleObjectException) {
            true
        }

    internal companion object {
        const val WAIT = 15_000L
        private const val FIND_WAIT = 2_000L
        private const val SETTLE = 600L
        private const val MAX_FLINGS = 10
    }
}

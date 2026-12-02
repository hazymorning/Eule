package io.github.hazymorning.zuhause.emulatorrun

import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until

/**
 * What the owner does with the app, checked by its outcome rather than by a picture: the [ScrollChecks] of Home and
 * the [SliderChecks]. Every check runs; the failures are reported together, each with a screenshot.
 */
internal class UseChecks(private val app: AppDriver) {
    private val device = app.device
    private val failures = mutableListOf<String>()

    fun run() {
        val scroll = ScrollChecks(app)
        val sliders = SliderChecks(app)
        attempt { scroll.afterSigningIn() }
        for (way in SheetClose.entries) attempt { scroll.afterWeatherClosed(way) }
        attempt { scroll.afterRoom() }
        attempt { scroll.afterEditMode() }
        attempt { sliders.brightnessDragged() }
        attempt { sliders.brightnessTapped() }
        attempt { sliders.volumeHeldAndDragged() }
        check(failures.isEmpty()) { failures.joinToString(separator = "\n") }
    }

    // Runs [check], keeps its failure with a screenshot, and goes back to Home for the next.
    private fun attempt(check: () -> Unit) {
        try {
            check()
        } catch (failure: IllegalStateException) {
            app.shot("failed")
            failures += failure.message.orEmpty()
            device.findObject(By.res(AppTags.SHEET_CLOSE))?.click()
            device.wait(Until.gone(By.res(AppTags.SHEET)), AppDriver.WAIT)
            device.findObject(By.res(AppTags.EDIT_DONE))?.click()
            device.findObject(By.res(AppTags.TAB_HOME))?.click()
        }
    }
}

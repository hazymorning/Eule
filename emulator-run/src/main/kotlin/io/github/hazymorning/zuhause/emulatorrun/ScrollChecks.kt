package io.github.hazymorning.zuhause.emulatorrun

import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import java.util.regex.Pattern
import kotlin.math.roundToInt

/**
 * Home scrolled to its end under thumb swipes after signing in, after each way of closing a sheet, after a room and
 * after edit mode: the end must come into view, clear of the player and the navigation floating over the list.
 */
internal class ScrollChecks(private val app: AppDriver) {
    private val device = app.device

    fun afterSigningIn() {
        homeEnd(after = "signing in")
    }

    /** The weather sheet opened and closed by [way], then Home scrolled to its end. */
    fun afterWeatherClosed(way: SheetClose) {
        app.homeTop()
        app.await(By.res(AppTags.WEATHER)).click()
        app.await(By.res(AppTags.SHEET_CLOSE))
        device.waitForIdle()
        val sheet = app.await(By.res(AppTags.SHEET)).visibleBounds
        when (way) {
            SheetClose.Button -> {
                app.await(By.res(AppTags.SHEET_CLOSE)).click()
            }

            SheetClose.Back -> {
                device.pressBack()
            }

            SheetClose.Scrim -> {
                device.click(sheet.centerX(), sheet.top - pixels(SCRIM_ABOVE))
            }

            SheetClose.Pull -> {
                val x = sheet.centerX()
                val foot = device.displayHeight - pixels(PULL_TO_FOOT)
                device.swipe(x, sheet.top + pixels(PULL_FROM), x, foot, PULL_STEPS)
            }
        }
        check(device.wait(Until.gone(By.res(AppTags.SHEET)), AppDriver.WAIT)) {
            "The weather sheet stayed open after it was closed ${way.done}."
        }
        homeEnd(after = "the weather sheet was closed ${way.done}")
    }

    /** A room opened from Home and left with Back, then Home scrolled to its end. */
    fun afterRoom() {
        app.homeTop()
        app.screenList()?.fling(Direction.DOWN)
        app.await(By.res(AppTags.ROOM)).click()
        check(device.wait(Until.gone(By.res(AppTags.HOME_SETTINGS)), AppDriver.WAIT)) { "The room did not open." }
        device.waitForIdle()
        device.pressBack()
        homeEnd(after = "a room was left with Back")
    }

    /** Edit mode opened on Home by a long press and closed with Done, then Home scrolled to its end. */
    fun afterEditMode() {
        app.homeTop()
        app.scrolledTo(By.res(AppTags.CEILING)).longClick()
        app.await(By.res(AppTags.EDIT_DONE)).click()
        check(device.wait(Until.gone(By.res(AppTags.EDIT_DONE)), AppDriver.WAIT)) { "Edit mode did not close." }
        homeEnd(after = "edit mode was closed")
    }

    // Thumb swipes up the lower half of the screen, quick and slow, on the left and on the right, until the list stops
    // moving: Home's end must then be in view, its rooms clear of the player and the navigation over the list.
    private fun homeEnd(after: String) {
        app.homeTop()
        var swipes = 0
        var hasMoved: Boolean
        do {
            val before = listed()
            val isEven = swipes % 2 == 0
            val x = device.displayWidth * (if (isEven) LEFT else RIGHT) / PERCENT
            val from = device.displayHeight * SWIPE_FROM / PERCENT
            val to = device.displayHeight * SWIPE_TO / PERCENT
            device.swipe(x, from, x, to, if (isEven) QUICK_STEPS else SLOW_STEPS)
            device.waitForIdle()
            hasMoved = listed() != before
            if (hasMoved) swipes++
            check(swipes <= MAX_SWIPES) { "After $after, Home was still moving after $MAX_SWIPES swipes." }
        } while (hasMoved)
        check(swipes > 0) { "After $after, Home did not move under a thumb swipe." }
        val room = device.findObject(By.res(AppTags.ROOM))?.visibleBounds
        val bars = app.await(By.res(AppTags.BARS)).visibleBounds.top
        checkNotNull(room) { "After $after, Home stopped short of its end: its rooms are out of view." }
        check(room.bottom <= bars) {
            "After $after, Home stopped short of its end: its rooms at $room reach under the bars at $bars."
        }
    }

    // What Home's list shows, and where: it changes as the list moves.
    private fun listed(): String =
        device.findObjects(By.res(LISTED)).joinToString { "${it.resourceName}@${it.visibleBounds.top}" }

    private fun pixels(dp: Int): Int = (dp * device.displayWidth.toFloat() / device.displaySizeDp.x).roundToInt()

    private companion object {
        val LISTED: Pattern = Pattern.compile("home_.*|card_.*|room_.*")
        const val PERCENT = 100
        const val LEFT = 35
        const val RIGHT = 65
        const val SWIPE_FROM = 75
        const val SWIPE_TO = 30
        const val QUICK_STEPS = 30
        const val SLOW_STEPS = 120
        const val MAX_SWIPES = 12
        const val SCRIM_ABOVE = 12
        const val PULL_FROM = 40
        const val PULL_TO_FOOT = 40
        const val PULL_STEPS = 60
    }
}

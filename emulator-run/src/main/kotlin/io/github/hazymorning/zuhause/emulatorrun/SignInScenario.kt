package io.github.hazymorning.zuhause.emulatorrun

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.Test
import java.io.File
import java.util.regex.Pattern

/**
 * A fresh install's way home and a tour of the app: the release app without a sign-in, an address typed on Connect,
 * Home Assistant's own sign-in page, the room proposal when self-setup makes one, then Home, each tab, a room, a
 * light's sheet, edit mode opened by a long press in the room, the weather sheet and Settings, first in the light
 * theme and again in the dark one. Each step leaves a screenshot `SignInScenario_<n>_<step>.png`. The app's controls
 * are found by their test tags, the sign-in page by its fields.
 */
class SignInScenario {
    private val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
    private var step = 0

    @Test
    fun tidy() {
        Instance.Tidy.requireReachable()
        device.executeShellCommand("pm clear $APP_PACKAGE")
        device.executeShellCommand("pm grant $APP_PACKAGE android.permission.ACCESS_LOCAL_NETWORK")
        device.pressHome()
        device.executeShellCommand("am start -W -n $APP_PACKAGE/.MainActivity")

        await(By.res(ENTER_ADDRESS)).click()
        shot("connect")
        val field = await(By.res(ADDRESS))
        (field.findObject(By.clazz(EDIT_TEXT)) ?: field).text = Instance.Tidy.address
        shot("address")
        await(By.res(CONNECT)).click()

        await(By.text("Log in"), PAGE_WAIT)
        val fields = device.findObjects(By.clazz(EDIT_TEXT))
        check(fields.size >= 2) { "The sign-in page shows ${fields.size} fields, not the username and password." }
        type(fields[0], USERNAME)
        type(fields[1], PASSWORD)
        shot("sign-in")
        // The keyboard covers the Log in button; Enter in the password field sends the form.
        device.pressEnter()

        await(By.res(Pattern.compile("$PROPOSAL_USE|$HOME_SETTINGS")), HOME_WAIT)
        device.findObject(By.res(PROPOSAL_USE))?.let { use ->
            shot("proposal")
            use.click()
        }
        await(By.res(HOME_SETTINGS))
        try {
            tour(theme = "light")
            device.executeShellCommand("cmd uimode night yes")
            // The activity is created again in the dark theme, on the same screen.
            device.wait(Until.gone(By.res(HOME_SETTINGS)), THEME_WAIT)
            await(By.res(HOME_SETTINGS))
            tour(theme = "dark")
        } finally {
            device.executeShellCommand("cmd uimode night no")
        }
    }

    // From Home and back to it: Home, the tabs, a room and a light's sheet, the weather sheet, Settings.
    private fun tour(theme: String) {
        homeTop()
        shot("home-$theme")
        for ((tab, name) in TABS) {
            await(By.res(tab)).click()
            await(By.res(tab).selected(true))
            shot("$name-$theme")
        }
        await(By.res(TAB_HOME)).click()
        await(By.res(HOME_SETTINGS))

        // The room card's light button sits at its foot, away from the centre that opens the room.
        val room = room()
        shot("home-end-$theme")
        room.click()
        check(device.wait(Until.gone(By.res(HOME_SETTINGS)), WAIT)) { "The room did not open over Home." }
        shot("room-$theme")
        sheet(scrolledTo(By.res(LIGHT)), "light-$theme")
        // A long press on a card opens edit mode; Done closes it.
        scrolledTo(By.res(LIGHT)).longClick()
        await(By.res(EDIT_DONE))
        shot("room-edit-$theme")
        await(By.res(EDIT_DONE)).click()
        check(device.wait(Until.gone(By.res(EDIT_DONE)), WAIT)) { "Edit mode did not close." }
        device.pressBack()
        // Home keeps its scroll, which took its top out of view.
        homeTop()

        sheet(await(By.res(WEATHER)), "weather-$theme")

        homeTop().click()
        await(By.res(SETTINGS))
        shot("settings-$theme")
        device.pressBack()
        homeTop()
    }

    // Opens the sheet of [card] by a tap on its icon, away from its buttons and slider, and closes it with Back.
    private fun sheet(card: UiObject2, name: String) {
        val bounds = card.visibleBounds
        device.click(bounds.left + bounds.width() / QUARTER, bounds.top + bounds.height() / QUARTER)
        await(By.res(SHEET_CLOSE))
        shot(name)
        device.pressBack()
        check(device.wait(Until.gone(By.res(SHEET_CLOSE)), WAIT)) { "The $name sheet did not close." }
    }

    // Home's settings button with Home at its very top: the list scrolls under the status bar, which takes a tap on
    // anything below it.
    private fun homeTop(): UiObject2 {
        // A room or a sheet that is still closing must not be taken for Home's list.
        device.waitForIdle()
        val list = screenList()
        var flings = 0
        while (list?.fling(Direction.UP) == true && flings < MAX_FLINGS) flings++
        return await(By.res(HOME_SETTINGS))
    }

    // Home's room card at the end of Home, where it is clear of the player and the navigation that float over the list.
    private fun room(): UiObject2 {
        screenList()?.fling(Direction.DOWN)
        return await(By.res(ROOM))
    }

    // A control scrolled into view, down and then up: a lazy list composes only what it shows.
    private fun scrolledTo(selector: BySelector): UiObject2 {
        device.wait(Until.findObject(selector), FIND_WAIT)?.let { return it }
        val list = screenList()
        return list?.scrollUntil(Direction.DOWN, Until.findObject(selector))
            ?: list?.scrollUntil(Direction.UP, Until.findObject(selector))
            ?: await(selector)
    }

    // The screen's list: the tallest scrollable, since Home's rooms carousel scrolls too, sideways.
    private fun screenList(): UiObject2? =
        device.findObjects(By.scrollable(true)).maxByOrNull { it.visibleBounds.height() }

    // A screenshot fails the scenario when it waits in vain, so the last one shows where it stopped.
    private fun await(selector: BySelector, timeout: Long = WAIT): UiObject2 =
        device.wait(Until.findObject(selector), timeout) ?: run {
            shot("missing")
            error("Nothing matching $selector appeared within $timeout ms.")
        }

    // The page's fields take typed keys: their input events are what the page listens to.
    private fun type(field: UiObject2, text: String) {
        field.click()
        device.executeShellCommand("input text $text")
    }

    // Waits for the screen to settle first, so a transition or a sheet's rise is over.
    private fun shot(name: String) {
        device.waitForIdle()
        Thread.sleep(SETTLE)
        step++
        val file = File(outputDirectory(), "SignInScenario_${step}_$name.png")
        check(device.takeScreenshot(file)) { "No screenshot at $file." }
    }

    private companion object {
        // The app's TestTags. This module runs against the minified release APK and cannot import them.
        const val ENTER_ADDRESS = "connect_enter_address"
        const val ADDRESS = "connect_address"
        const val CONNECT = "connect"
        const val PROPOSAL_USE = "proposal_use"
        const val HOME_SETTINGS = "home_settings"
        const val ROOM = "room_living_room"
        const val LIGHT = "card_light.living_room_ceiling"
        const val WEATHER = "home_weather"
        const val SETTINGS = "settings"
        const val SHEET_CLOSE = "sheet_close"
        const val EDIT_DONE = "edit_done"
        const val TAB_HOME = "tab_home"
        val TABS =
            listOf(
                "tab_music" to "music",
                "tab_remote" to "remote",
                "tab_lights" to "lights",
                "tab_favourites" to "favourites",
            )

        const val EDIT_TEXT = "android.widget.EditText"
        const val USERNAME = "owner"
        const val PASSWORD = "owner-test-password"
        const val WAIT = 15_000L
        const val PAGE_WAIT = 30_000L
        const val HOME_WAIT = 60_000L
        const val THEME_WAIT = 5_000L
        const val FIND_WAIT = 2_000L
        const val SETTLE = 600L
        const val QUARTER = 4
        const val MAX_FLINGS = 10
    }
}

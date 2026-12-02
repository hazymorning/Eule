package io.github.hazymorning.zuhause.emulatorrun

import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import io.github.hazymorning.zuhause.emulatorrun.AppTags.CEILING
import io.github.hazymorning.zuhause.emulatorrun.AppTags.EDIT_DONE
import io.github.hazymorning.zuhause.emulatorrun.AppTags.HOME_SETTINGS
import io.github.hazymorning.zuhause.emulatorrun.AppTags.SHEET_CLOSE
import org.junit.Test
import java.io.File
import java.util.regex.Pattern

/**
 * A fresh install's way home and a tour of the app: the release app without a sign-in, an address typed on Connect,
 * Home Assistant's own sign-in page, the room proposal when self-setup makes one, then Home, each tab, a room, a
 * light's sheet, edit mode opened by a long press in the room, the weather sheet and Settings, first in the light
 * theme and again in the dark one. Each step leaves a screenshot `SignInScenario_<n>_<step>.png`. Between the two
 * tours the [UseChecks] run while the screen is recorded into `SignInScenario_checks.mp4`.
 */
class SignInScenario {
    private val app = AppDriver(scenario = "SignInScenario")
    private val device = app.device

    @Test
    fun tidy() {
        Instance.Tidy.requireReachable()
        device.executeShellCommand("pm clear $APP_PACKAGE")
        device.executeShellCommand("pm grant $APP_PACKAGE android.permission.ACCESS_LOCAL_NETWORK")
        device.pressHome()
        device.executeShellCommand("am start -W -n $APP_PACKAGE/.MainActivity")

        app.await(By.res(AppTags.ENTER_ADDRESS)).click()
        app.shot("connect")
        val field = app.await(By.res(AppTags.ADDRESS))
        (field.findObject(By.clazz(EDIT_TEXT)) ?: field).text = Instance.Tidy.address
        app.shot("address")
        app.await(By.res(AppTags.CONNECT)).click()

        app.await(By.text("Log in"), PAGE_WAIT)
        val fields = device.findObjects(By.clazz(EDIT_TEXT))
        check(fields.size >= 2) { "The sign-in page shows ${fields.size} fields, not the username and password." }
        type(fields[0], USERNAME)
        type(fields[1], PASSWORD)
        app.shot("sign-in")
        // The keyboard covers the Log in button; Enter in the password field sends the form.
        device.pressEnter()

        app.await(By.res(Pattern.compile("${AppTags.PROPOSAL_USE}|$HOME_SETTINGS")), HOME_WAIT)
        device.findObject(By.res(AppTags.PROPOSAL_USE))?.let { use ->
            app.shot("proposal")
            use.click()
        }
        app.await(By.res(HOME_SETTINGS))
        try {
            tour(theme = "light")
            recordScreen(File(outputDirectory(), "SignInScenario_checks.mp4")) { UseChecks(app).run() }
            app.homeTop()
            device.executeShellCommand("cmd uimode night yes")
            // The activity is created again in the dark theme, on the same screen.
            device.wait(Until.gone(By.res(HOME_SETTINGS)), THEME_WAIT)
            app.await(By.res(HOME_SETTINGS))
            tour(theme = "dark")
        } finally {
            device.executeShellCommand("cmd uimode night no")
        }
    }

    // From Home and back to it: Home, the tabs, a room and a light's sheet, the weather sheet, Settings.
    private fun tour(theme: String) {
        app.homeTop()
        app.shot("home-$theme")
        for ((tab, name) in TABS) {
            app.await(By.res(tab)).click()
            app.await(By.res(tab).selected(true))
            app.shot("$name-$theme")
        }
        app.await(By.res(AppTags.TAB_HOME)).click()
        app.await(By.res(HOME_SETTINGS))

        // The room card's light button sits at its foot, away from the centre that opens the room.
        val room = room()
        app.shot("home-end-$theme")
        room.click()
        check(device.wait(Until.gone(By.res(HOME_SETTINGS)), AppDriver.WAIT)) { "The room did not open over Home." }
        app.shot("room-$theme")
        sheet(app.scrolledTo(By.res(CEILING)), "light-$theme")
        // A long press on a card opens edit mode; Done closes it.
        app.scrolledTo(By.res(CEILING)).longClick()
        app.await(By.res(EDIT_DONE))
        app.shot("room-edit-$theme")
        app.await(By.res(EDIT_DONE)).click()
        check(device.wait(Until.gone(By.res(EDIT_DONE)), AppDriver.WAIT)) { "Edit mode did not close." }
        device.pressBack()
        // Home keeps its scroll, which took its top out of view.
        app.homeTop()

        sheet(app.await(By.res(AppTags.WEATHER)), "weather-$theme")

        app.homeTop().click()
        app.await(By.res(AppTags.SETTINGS))
        app.shot("settings-$theme")
        device.pressBack()
        app.homeTop()
    }

    // Opens the sheet of [card] by a tap on its icon, away from its buttons and slider, and closes it with Back.
    private fun sheet(card: UiObject2, name: String) {
        val bounds = card.visibleBounds
        device.click(bounds.left + bounds.width() / QUARTER, bounds.top + bounds.height() / QUARTER)
        app.await(By.res(SHEET_CLOSE))
        app.shot(name)
        device.pressBack()
        check(device.wait(Until.gone(By.res(SHEET_CLOSE)), AppDriver.WAIT)) { "The $name sheet did not close." }
    }

    // Home's room card at the end of Home, where it is clear of the player and the navigation that float over the list.
    private fun room(): UiObject2 {
        app.screenList()?.fling(Direction.DOWN)
        return app.await(By.res(AppTags.ROOM))
    }

    // The page's fields take typed keys: their input events are what the page listens to.
    private fun type(field: UiObject2, text: String) {
        field.click()
        device.executeShellCommand("input text $text")
    }

    private companion object {
        val TABS =
            listOf(
                AppTags.TAB_MUSIC to "music",
                AppTags.TAB_REMOTE to "remote",
                AppTags.TAB_LIGHTS to "lights",
                AppTags.TAB_FAVOURITES to "favourites",
            )

        const val EDIT_TEXT = "android.widget.EditText"
        const val USERNAME = "owner"
        const val PASSWORD = "owner-test-password"
        const val PAGE_WAIT = 30_000L
        const val HOME_WAIT = 60_000L
        const val THEME_WAIT = 5_000L
        const val QUARTER = 4
    }
}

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
 * A fresh install's way home: the release app without a sign-in, an address typed on Connect, Home Assistant's own
 * sign-in page, the room proposal when self-setup makes one, Home, a room and back. Each step leaves a screenshot
 * `SignInScenario_<n>_<step>.png`. The app's controls are found by their test tags, the sign-in page by its fields.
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
        shot("home")
        val room = room()
        // The room card also holds the room's light button: the name opens the room.
        (room.findObject(By.text(ROOM_NAME)) ?: room).click()
        check(device.wait(Until.gone(By.res(HOME_SETTINGS)), WAIT)) { "The room did not open over Home." }
        shot("room")
        device.pressBack()
        await(By.res(HOME_SETTINGS))
        shot("back")
    }

    // Home's room card, scrolled into view: Home composes only what it shows.
    private fun room(): UiObject2 {
        val card = By.res(ROOM)
        return device.findObject(card)
            ?: await(By.scrollable(true)).scrollUntil(Direction.DOWN, Until.findObject(card))
            ?: await(card)
    }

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

    private fun shot(name: String) {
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

        const val ROOM_NAME = "Living Room"
        const val EDIT_TEXT = "android.widget.EditText"
        const val USERNAME = "owner"
        const val PASSWORD = "owner-test-password"
        const val WAIT = 15_000L
        const val PAGE_WAIT = 30_000L
        const val HOME_WAIT = 60_000L
    }
}

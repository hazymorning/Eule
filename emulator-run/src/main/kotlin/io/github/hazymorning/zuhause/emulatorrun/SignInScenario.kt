package io.github.hazymorning.zuhause.emulatorrun

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.Test
import java.io.File

/**
 * A fresh install's way home: the release app without a sign-in, an address typed on Connect, Home Assistant's own
 * sign-in page, Home, a room and back. Each step leaves a screenshot `SignInScenario_<n>_<step>.png`.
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

        await(By.text("Enter an address")).click()
        shot("connect")
        await(By.clazz(EDIT_TEXT)).text = Instance.Tidy.address
        shot("address")
        await(By.text("Connect")).click()

        await(By.text("Log in"), PAGE_WAIT)
        val fields = device.findObjects(By.clazz(EDIT_TEXT))
        check(fields.size >= 2) { "The sign-in page shows ${fields.size} fields, not the username and password." }
        type(fields[0], USERNAME)
        type(fields[1], PASSWORD)
        shot("sign-in")
        // The keyboard covers the Log in button; Enter in the password field sends the form.
        device.pressEnter()

        await(By.text(ROOM), HOME_WAIT)
        shot("home")
        await(By.text(ROOM)).click()
        device.waitForIdle()
        shot("room")
        device.pressBack()
        await(By.text(ROOM))
        shot("back")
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
        const val EDIT_TEXT = "android.widget.EditText"
        const val USERNAME = "owner"
        const val PASSWORD = "owner-test-password"
        const val ROOM = "Living Room"
        const val WAIT = 15_000L
        const val PAGE_WAIT = 30_000L
        const val HOME_WAIT = 60_000L
    }
}

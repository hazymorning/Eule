package io.github.hazymorning.balm

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import io.github.hazymorning.balm.data.BlockKind
import io.github.hazymorning.balm.ha.ConnectionStatus
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters

// One-off checks on an emulator of the fixes after the review; they leave the repository once they ran.
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class ChecksTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val ha = HomeAssistant()
    private val slow = 120_000L
    private val id = "switch.decorative_lights"

    private fun log(text: String) { Log.i("BalmCheck", text) }
    private fun App.shownState() = pageText("String($READY && document.querySelector('#r')?.textContent)")

    @Test
    fun c09_reloadAndLinkWithinThePage(): Unit = App().use { app ->
        val module = app.graph.library.add(
            BlockKind.MODULE,
            "Check reload",
            """<p id="r" data-entity="$id">{{ $id }}</p>
               <button id="t" data-entity="$id" data-action="switch.toggle">Toggle</button>
               <a id="room" href="?room=kitchen">Kitchen</a>""",
        )
        try {
            until("the module", slow) { app.has("#r") }
            // The states change after the page was built: a reload must still show the newest one.
            repeat(2) {
                val next = if (ha.state(id) == "on") "off" else "on"
                ha.call("switch.turn_$next", id)
                until("shown $next", slow) { app.shownState() == next }
            }
            val now = ha.state(id)
            app.page("window.before = 1; setTimeout(() => location.reload(), 100); 0")
            until("a new document after the reload", slow) { app.pageText("String($READY && window.before === undefined)") == "true" }
            until("$now after the reload", 20_000) { app.shownState() == now }
            log("reload shows the newest state: $now")

            val turned = if (now == "on") "off" else "on"
            ha.call("switch.turn_$turned", id)
            until("$turned live after the reload", 20_000) { app.shownState() == turned }
            log("reload stays live: $turned")

            app.page("window.before = 1; setTimeout(() => document.querySelector('#room').click(), 100); 0")
            until("the linked page", slow) {
                app.pageText("String($READY && window.before === undefined && location.search)") == "?room=kitchen"
            }
            until("$turned on the linked page", 20_000) { app.shownState() == turned }
            val back = if (turned == "on") "off" else "on"
            ha.call("switch.turn_$back", id)
            until("$back live on the linked page", 20_000) { app.shownState() == back }
            log("linked page shows and follows the state: $back")

            app.tap("#t")
            until("the tap switched Home Assistant", 20_000) { ha.state(id) != back }
            log("a tap on the linked page calls the action: ${ha.state(id)}")
        } finally {
            app.graph.library.delete(module.id)
        }
    }

    @Test
    fun c10_signInAgain(): Unit = App().use { app ->
        val again = context.getString(R.string.connection_sign_in_again)
        app.find(By.res("open-settings"), slow).click()
        app.scrollToAndTap(By.res("open-connection"))
        app.scrollToAndTap(By.text(again))
        val fields = { app.device.findObjects(By.clazz("android.widget.EditText")).takeIf { it.size >= 2 } }
        for ((index, text) in listOf(ha.username, ha.password).withIndex()) {
            eventually("login field ${index + 1}", slow) { fields()?.get(index)?.also { it.click() } }
            until("the focus in login field ${index + 1}") { fields()?.get(index)?.isFocused == true }
            app.type(text)
        }
        log("login page at ${app.device.findObject(By.textContains("10.0.2.2"))?.text}")
        app.device.pressEnter()
        until("back on the connection screen, connected", slow) {
            fields() == null && app.device.hasObject(By.text(again)) &&
                app.graph.connection.status.value is ConnectionStatus.Connected
        }
        log("signed in again: ${app.graph.connection.status.value}")
    }

    /** Scrolls the screen until [target] shows, then taps it; a screen that is still moving gets searched afresh. */
    private fun App.scrollToAndTap(target: androidx.test.uiautomator.BySelector) {
        eventually("$target", slow) {
            val found = device.findObject(target)
            if (found == null) {
                device.findObject(By.scrollable(true))?.scroll(Direction.DOWN, 1f)
                device.waitForIdle()
                null
            } else {
                found.click()
                true
            }
        }
    }
}

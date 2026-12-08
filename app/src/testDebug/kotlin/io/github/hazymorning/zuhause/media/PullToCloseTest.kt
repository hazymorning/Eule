package io.github.hazymorning.zuhause.media

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.design.navigation.TitledList
import io.github.hazymorning.zuhause.design.theme.ZuhauseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * A player's page closes on a pull down past its top, as its sheet does: let go far enough down, or flung, it closes
 * once; a little pull springs back, and the list's own scrolling leaves it where it is.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class PullToCloseTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    @Test
    fun aPullDownFarEnoughClosesThePageOnce() {
        assertEquals(1, closesAfter(pull = 200.dp))
    }

    @Test
    fun aLittlePullSpringsBack() {
        assertEquals(0, closesAfter(pull = 40.dp))
    }

    @Test
    fun scrollingTheListUpClosesNothing() {
        assertEquals(0, closesAfter(pull = (-300).dp))
    }

    // How often the page closes after a slow pull of [pull] down, up where negative, from the middle of the page.
    private fun closesAfter(pull: Dp): Int {
        var closed = 0
        Robolectric.buildActivity(ComponentActivity::class.java).use { controller ->
            controller.setup().get().setContent {
                ZuhauseTheme {
                    TitledList(title = TITLE, contentPadding = PaddingValues(), onClose = { closed++ }) {
                        items(count = ROWS) { row -> BasicText(text = "Row $row") }
                    }
                }
            }
            compose.onRoot().performTouchInput {
                val step = pull.toPx() / STEPS
                down(center)
                repeat(STEPS) { moveBy(Offset(x = 0f, y = step), delayMillis = SLOW_MILLIS) }
                up()
            }
            compose.waitForIdle()
        }
        return closed
    }

    private companion object {
        const val TITLE = "Remote"
        const val ROWS = 60
        const val STEPS = 20

        // Slow enough that only the distance can close the page: a step of 10 dp every 50 ms is 200 dp a second.
        const val SLOW_MILLIS = 50L
    }
}

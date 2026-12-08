package io.github.hazymorning.zuhause

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.navigation.HeadPower
import io.github.hazymorning.zuhause.design.navigation.RoomBar
import io.github.hazymorning.zuhause.design.navigation.TitledList
import io.github.hazymorning.zuhause.design.navigation.rememberHeadLevel
import io.github.hazymorning.zuhause.design.room.RoomHero
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.ZuhauseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The button beside a page's head stands in the middle of the words beside it, wherever the page has scrolled to: a
 * page's action in the middle of its large title and subtitle, however many lines they take, at any size of type, and
 * going up with them as they go, no bar coming in over the page; a room's button, on the one bar that stays, in the
 * middle of the room's name and line at rest and of the bar's own words once those have come in.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xhdpi")
class HeadLevelTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    @Test
    fun aPagesButtonStandsInTheMiddleOfItsTitleAndSubtitle() {
        for (fontScale in listOf(1f, 2f)) {
            for (title in listOf(TITLE, LONG_TITLE)) {
                for (subtitle in listOf(null, SUBTITLE, LONG_SUBTITLE)) {
                    measure(fontScale, content = { Page(title = title, subtitle = subtitle) }) {
                        val words = Span(top = text(title).top, bottom = text(subtitle ?: title).bottom)
                        assertLevel(words, "$title over $subtitle at $fontScale")
                    }
                }
            }
        }
    }

    @Test
    fun asThePageScrollsTheButtonGoesUpWithItsWordsAndNoBarComesIn() {
        for (fontScale in listOf(1f, 2f)) {
            measure(fontScale, content = { Page(title = TITLE, subtitle = LONG_SUBTITLE) }) {
                val rest = Span(top = text(TITLE).top, bottom = text(LONG_SUBTITLE).bottom)
                scroll(by = A_LITTLE)
                val gone = A_LITTLE.value * density
                val shifted = Span(top = rest.top - gone, bottom = rest.bottom - gone)
                assertLevel(shifted, "a little scrolled at $fontScale")
                scroll(by = FAR)
                val bar = compose.onAllNodesWithTag(TestTags.BAR_WORDS, useUnmergedTree = true).fetchSemanticsNodes()
                assertTrue("A page far scrolled at $fontScale has no bar over it", bar.isEmpty())
            }
        }
    }

    @Test
    fun aRoomsButtonStandsInTheMiddleOfItsNameAndLineAsAPagesDoes() {
        for (fontScale in listOf(1f, 2f)) {
            measure(fontScale, content = { Room() }) {
                val words = Span(top = text(ROOM).top, bottom = text(SUBTITLE).bottom)
                assertLevel(words, "a room at $fontScale")
                scroll(by = FAR)
                assertInTheBarsWords("a room far scrolled at $fontScale")
            }
        }
    }

    // A page whose head has an action, over sections enough to scroll far.
    @Composable
    private fun Page(title: String, subtitle: String?) {
        TitledList(
            title = title,
            subtitle = subtitle,
            action = { Box(Modifier.size(Sizes.headerButton).testTag(ACTION)) },
            contentPadding = PaddingValues(),
        ) {
            items(SECTIONS) { Box(Modifier.fillMaxWidth().height(Sizes.tile)) }
        }
    }

    // A room without a picture, its power at the end of its bar, as a room lays them out.
    @Composable
    private fun Room() {
        val list = rememberLazyListState()
        val level = rememberHeadLevel(list)
        Box(Modifier.fillMaxSize()) {
            LazyColumn(state = list, modifier = Modifier.fillMaxSize()) {
                item { RoomHero(name = ROOM, line = SUBTITLE, level = level) }
                items(SECTIONS) { Box(Modifier.fillMaxWidth().height(Sizes.tile)) }
            }
            RoomBar(
                name = ROOM,
                isRevealed = false,
                line = SUBTITLE,
                power = HeadPower(description = ACTION, state = ACTION, onTurnOff = {}, isActive = true),
                level = level,
            )
        }
    }

    // Shows [content] on a phone at [fontScale], in the theme, and measures it.
    private fun measure(fontScale: Float, content: @Composable () -> Unit, check: () -> Unit) {
        RuntimeEnvironment.setFontScale(fontScale)
        Robolectric.buildActivity(ComponentActivity::class.java).use { controller ->
            val activity = controller.setup().get()
            density = activity.resources.displayMetrics.density
            activity.setContent { ZuhauseTheme { content() } }
            compose.waitForIdle()
            check()
        }
    }

    private var density = 1f

    // Scrolls the page's list [by] so far down.
    private fun scroll(by: Dp) {
        val vertical = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
        compose.onAllNodes(vertical and hasScrollAction()).onFirst().performSemanticsAction(SemanticsActions.ScrollBy) {
            it(0f, by.value * density)
        }
        compose.waitForIdle()
    }

    // The button stands in the middle of [words], to a fraction of a pixel.
    private fun assertLevel(words: Span, what: String) {
        val middle = button().middle / density
        assertEquals("The middle of the button beside $what, in dp", words.middle / density, middle, TOLERANCE)
    }

    // The button stands in the middle of the bar's own words, which have come in at its top.
    private fun assertInTheBarsWords(what: String) {
        val words = compose.onNodeWithTag(TestTags.BAR_WORDS, useUnmergedTree = true).fetchSemanticsNode().span()
        val middle = button().middle / density
        assertEquals("The middle of the button, $what, in dp", words.middle / density, middle, TOLERANCE)
    }

    // The button: a page's action, or the power at the end of a room's bar, which both go by [ACTION].
    private fun button(): Span =
        compose
            .onAllNodes(hasTestTag(ACTION) or hasContentDescription(ACTION), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .first()
            .span()

    private fun text(text: String): Span =
        compose.onAllNodesWithText(text, useUnmergedTree = true).fetchSemanticsNodes().first().span()

    // A node's top and bottom in the window, unclipped, in pixels.
    private class Span(val top: Float, val bottom: Float) {
        val middle: Float get() = (top + bottom) / 2
    }

    private fun SemanticsNode.span(): Span = Span(top = positionInRoot.y, bottom = positionInRoot.y + size.height)
}

private const val TITLE = "Licht"
private const val LONG_TITLE = "Alle Lampen im ganzen Haus"
private const val SUBTITLE = "4 von 18 Lichtern an"
private const val LONG_SUBTITLE = "Wohnzimmer, Küche, Flur und Schlafzimmer, alle mit Licht an"
private const val ROOM = "Wohnzimmer"
private const val ACTION = "action"
private const val SECTIONS = 12

// How far the page scrolls: a little, less than the subtitle is tall, and far, past the whole head.
private val A_LITTLE = 6.dp
private val FAR = 400.dp
private const val TOLERANCE = 0.6f

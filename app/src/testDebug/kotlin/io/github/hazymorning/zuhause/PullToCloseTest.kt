package io.github.hazymorning.zuhause

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import io.github.hazymorning.zuhause.design.navigation.TitledList
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.ZuhauseTheme
import io.github.hazymorning.zuhause.feature.players
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.recordedHome
import io.github.hazymorning.zuhause.home.FavouritesScreen
import io.github.hazymorning.zuhause.home.homeUiState
import io.github.hazymorning.zuhause.home.shownRooms
import io.github.hazymorning.zuhause.media.RemoteScreen
import io.github.hazymorning.zuhause.media.remoteUiState
import io.github.hazymorning.zuhause.render.appState
import io.github.hazymorning.zuhause.room.RoomScreen
import io.github.hazymorning.zuhause.room.RoomUiState
import io.github.hazymorning.zuhause.room.roomUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
 * A page that closes goes back on a pull down as on the back gesture: while the finger pulls, the screen beneath is
 * there under the page, which goes down as far as the finger; let go on its way down, or still and far enough down,
 * the page goes, once; let go still a little way down, or on its way back up, it comes back and the screen beneath
 * goes. The pull starts wherever the page takes no drag of its own: on the remote's title, its keys and its rockers, on
 * all favourites' title and cards, on a room's name and cards. Only the remote's D-pad keeps a swipe for the TV.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class PullToCloseTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    // What the real pages show of the recorded home, once they have been shown: the first favourite's name, and the
    // room.
    private var favourite: String? = null
    private var room: RoomUiState? = null

    @Test
    fun aPullDownGoesDownWithTheFingerOverTheScreenBeneathAndBack() {
        val pull = pulled(page = { Rows(closes = true) }, by = FAR)
        assertTrue("the screen beneath shows while the page is pulled", pull.showedBeneath)
        assertEquals("the page keeps to the finger", FAR.value * ON_ITS_WAY, pull.followed.value, KEEPS.value)
        assertEquals(listOf(BENEATH), pull.backStack)
    }

    @Test
    fun letGoOnItsWayDownALittlePullGoesBackToo() {
        assertEquals(listOf(BENEATH), pulled(page = { Rows(closes = true) }, by = LITTLE).backStack)
    }

    @Test
    fun letGoStillALittlePullComesBack() {
        val pull = pulled(page = { Rows(closes = true) }, by = LITTLE, letGo = { still() })
        assertEquals(listOf(BENEATH, PAGE), pull.backStack)
        assertFalse("the screen beneath goes once the page is back", pull.showsBeneathAfter)
    }

    @Test
    fun letGoStillFarEnoughDownItGoes() {
        assertEquals(listOf(BENEATH), pulled(page = { Rows(closes = true) }, by = FAR, letGo = { still() }).backStack)
    }

    @Test
    fun letGoOnItsWayBackUpItComesBack() {
        val pull = pulled(page = { Rows(closes = true) }, by = FAR, letGo = { backUp() })
        assertEquals(listOf(BENEATH, PAGE), pull.backStack)
        assertFalse(pull.showsBeneathAfter)
    }

    @Test
    fun scrollingTheListUpGoesNowhere() {
        val pull = pulled(page = { Rows(closes = true) }, by = -FAR, from = { onNodeWithText(row(MIDDLE)) })
        assertFalse(pull.showedBeneath)
        assertEquals(listOf(BENEATH, PAGE), pull.backStack)
    }

    @Test
    fun aPageThatDoesNotCloseSpringsBack() {
        val pull = pulled(page = { Rows(closes = false) }, by = FAR)
        assertFalse(pull.showedBeneath)
        assertEquals(listOf(BENEATH, PAGE), pull.backStack)
    }

    @Test
    fun theRemoteGoesBackFromItsTitleItsKeysItsRockersAndItsSources() {
        assertGoesBack(
            page = { Remote() },
            { onNodeWithText(string(R.string.remote_title)) },
            { onNodeWithContentDescription(string(R.string.remote_mute)) },
            { onNodeWithContentDescription(string(R.string.remote_volume_up)) },
            { onAllNodesWithText(SOURCE).onFirst() },
        )
    }

    @Test
    fun allFavouritesGoBackFromTheirTitleAndTheirCards() {
        assertGoesBack(
            page = { Favourites() },
            { onNodeWithText(string(R.string.home_favourites)) },
            { onAllNodesWithText(checkNotNull(favourite)).onFirst() },
        )
    }

    @Test
    fun aRoomGoesBackFromItsNameAndItsCards() {
        assertGoesBack(
            page = { Room() },
            { onAllNodesWithText(checkNotNull(checkNotNull(room).summary.name)).onFirst() },
            { onAllNodesWithText(checkNotNull(room).cards.first { it.type == CardType.Light }.name).onFirst() },
        )
    }

    private fun assertGoesBack(page: @Composable () -> Unit, vararg starts: Finder) {
        starts.forEachIndexed { index, start ->
            val pull = pulled(page = page, by = FAR, from = start)
            assertTrue("from start $index the screen beneath shows", pull.showedBeneath)
            assertEquals("from start $index", listOf(BENEATH), pull.backStack)
        }
    }

    // What became of a pull of [by] down, up where negative, from what [from] finds on [page], let go as [letGo] says.
    private fun pulled(
        page: @Composable () -> Unit,
        by: Dp,
        from: Finder = { onNodeWithText(TITLE) },
        letGo: TouchInjectionScope.() -> Unit = { up() },
    ): Pull {
        val backStack = mutableStateListOf(BENEATH, PAGE)
        Robolectric.buildActivity(ComponentActivity::class.java).use { controller ->
            controller.setup().get().setContent {
                ZuhauseTheme {
                    NavDisplay(
                        backStack = backStack,
                        onBack = { backStack.removeLastOrNull() },
                        predictivePopTransitionSpec = { edge -> Motion.back(edge, byGesture = Motion.fadeAway) },
                        entryProvider = { key ->
                            NavEntry(key) {
                                if (key == BENEATH) Box(Modifier.fillMaxSize().testTag(BENEATH)) else page()
                            }
                        },
                    )
                }
            }
            val start = compose.from()
            val steps = { count: Int ->
                start.performTouchInput {
                    repeat(count) { moveBy(Offset(x = 0f, y = by.toPx() / STEPS), delayMillis = STEP_MILLIS) }
                }
                compose.waitForIdle()
            }
            // Past the touch slop first, then on.
            start.performTouchInput { down(center) }
            steps(STEPS - STEPS_ON)
            val before = start.getBoundsInRoot().top
            steps(STEPS_ON)
            val showedBeneath = compose.showsBeneath()
            val followed = start.getBoundsInRoot().top - before
            start.performTouchInput(letGo)
            compose.waitForIdle()
            return Pull(
                showedBeneath = showedBeneath,
                followed = followed,
                backStack = backStack.toList(),
                showsBeneathAfter = compose.showsBeneath(),
            )
        }
    }

    @Composable
    private fun Rows(closes: Boolean) {
        TitledList(title = TITLE, contentPadding = PaddingValues(), closes = closes) {
            items(count = ROWS) { BasicText(text = row(it)) }
        }
    }

    @Composable
    private fun Remote() {
        val state = appState(tidy)
        val players = players(state)
        RemoteScreen(
            state = remoteUiState(players, picked = players.first { it.isTv }.id),
            onPick = {},
            onSend = { _, _, _ -> },
            contentPadding = PaddingValues(),
            closes = true,
        )
    }

    @Composable
    private fun Favourites() {
        val state = homeUiState(appState(tidy))
        favourite = state.favourites.first().name
        FavouritesScreen(
            state = state,
            onSend = { _, _, _ -> },
            contentPadding = PaddingValues(),
            closes = true,
        )
    }

    @Composable
    private fun Room() {
        val state = appState(tidy)
        val shown = checkNotNull(roomUiState(state, checkNotNull(state.layout).shownRooms().first().id))
        room = shown
        RoomScreen(state = shown, onSend = { _, _, _ -> }, contentPadding = PaddingValues(), closes = true)
    }

    private fun ComposeTestRule.showsBeneath(): Boolean = onAllNodesWithTag(BENEATH).fetchSemanticsNodes().isNotEmpty()

    private fun string(id: Int): String = RuntimeEnvironment.getApplication().getString(id)

    private class Pull(
        val showedBeneath: Boolean,
        val followed: Dp,
        val backStack: List<String>,
        val showsBeneathAfter: Boolean,
    )

    private companion object {
        const val BENEATH = "beneath"
        const val PAGE = "page"
        const val TITLE = "Page"
        const val MIDDLE = 8
        const val ROWS = 60
        const val STEPS = 20

        // The steps of a pull after the first ones, which take it past the touch slop, and their share of it.
        const val STEPS_ON = 15
        const val ON_ITS_WAY = STEPS_ON / STEPS.toFloat()

        // A step of a 20th of the pull every 16 ms: 200 dp down in a third of a second, as a finger pulls.
        const val STEP_MILLIS = 16L

        // A finger at rest this long before it lifts lets go still.
        const val REST_MILLIS = 300L

        val FAR = 200.dp
        val LITTLE = 40.dp

        // How near the page keeps to the finger: within a pixel.
        val KEEPS = 1.dp

        // A source on the recorded home's TV.
        const val SOURCE = "HDMI 1"

        // The recorded home that the real pages show.
        val tidy by lazy { recordedHome("tidy") }

        fun row(index: Int): String = "Row $index"

        fun TouchInjectionScope.still() {
            advanceEventTime(REST_MILLIS)
            up()
        }

        fun TouchInjectionScope.backUp() {
            repeat(STEPS / 4) { moveBy(Offset(x = 0f, y = -FAR.toPx() / STEPS), delayMillis = STEP_MILLIS) }
            up()
        }
    }
}

private typealias Finder = ComposeTestRule.() -> SemanticsNodeInteraction

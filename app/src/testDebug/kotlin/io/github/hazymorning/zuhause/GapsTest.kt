package io.github.hazymorning.zuhause

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.card.CardAction
import io.github.hazymorning.zuhause.design.card.CardControl
import io.github.hazymorning.zuhause.design.card.CardLevel
import io.github.hazymorning.zuhause.design.card.CardLook
import io.github.hazymorning.zuhause.design.card.DeviceCard
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.navigation.TabHeader
import io.github.hazymorning.zuhause.design.room.RoomHero
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.ZuhauseTheme
import io.github.hazymorning.zuhause.haclient.Capabilities
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.home.HomeBlock
import io.github.hazymorning.zuhause.home.HomeScreen
import io.github.hazymorning.zuhause.home.HomeUiState
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.GroupId
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.layout.Section
import io.github.hazymorning.zuhause.room.RoomSummary
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The gaps the design keeps everywhere, measured on what the screens are built of: a section stands [Spacing.section]
 * under the head over it, as under any other section, with a heading or without; a head ends where its words end; a
 * section cut short ends with its words to show the rest, which stand [Spacing.group] under its cards and
 * [Spacing.section] over the next section; and every tile keeps its foot [Spacing.related] under its name and
 * [Spacing.inset] over its edge, whatever the foot shows. Each gap has one owner, so that two of them never add up to
 * one too wide.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w448dp-h997dp-xxhdpi")
class GapsTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    @Test
    fun aTabsFirstSectionStandsASectionUnderItsHead() = measure(
        content = {
            HeaderList(header = { TabHeader(title = TITLE, subtitle = SUBTITLE) }, contentPadding = PaddingValues()) {
                item { Box(Modifier.fillMaxWidth().height(Sizes.tile).testTag(FIRST)) }
            }
        },
    ) {
        assertGap(expected = Spacing.section, from = text(SUBTITLE).bottom, to = tagged(FIRST).top, what = "tab head")
    }

    @Test
    fun aStepPagesFirstSectionStandsASectionUnderItsTitle() = measure(
        content = {
            StepList(title = TITLE, subtitle = SUBTITLE, contentPadding = PaddingValues()) {
                item { Box(Modifier.fillMaxWidth().height(Sizes.tile).testTag(FIRST)) }
            }
        },
    ) {
        assertGap(expected = Spacing.section, from = text(SUBTITLE).bottom, to = tagged(FIRST).top, what = "large title")
    }

    @Test
    fun homesRoomsStandASectionUnderItsHeadWithoutAHeading() = measure(
        content = {
            HomeScreen(
                state =
                HomeUiState(
                    name = TITLE,
                    favourites = emptyList(),
                    rooms = listOf(room),
                    sections = listOf(HomeBlock(Section.Rooms)),
                ),
                onOpenRoom = {},
                onSend = { _, _, _ -> },
                contentPadding = PaddingValues(),
            )
        },
    ) {
        val rooms = tagged(TestTags.room(room.id.value)).top
        assertGap(expected = Spacing.section, from = lowestWordsAbove(rooms), to = rooms, what = "Home's head")
    }

    @Test
    fun aSectionCutShortEndsWhereItsWordsToShowTheRestEnd() = measure(
        content = {
            HomeScreen(
                state =
                HomeUiState(
                    name = TITLE,
                    favourites = emptyList(),
                    rooms = listOf(room),
                    sections =
                    listOf(
                        HomeBlock(Section.Own(GroupId(OWN)), name = OWN, cards = cards),
                        HomeBlock(Section.Rooms),
                    ),
                ),
                onOpenRoom = {},
                onSend = { _, _, _ -> },
                contentPadding = PaddingValues(),
            )
        },
    ) {
        val hidden = cards.size - Counts.sectionCards
        val resources = RuntimeEnvironment.getApplication().resources
        val words = text(resources.getQuantityString(R.plurals.section_more, hidden, hidden))
        val lastShown = tagged(TestTags.card(cards[Counts.sectionCards - 1].main.value))
        val rooms = tagged(TestTags.room(room.id.value))
        assertGap(expected = Spacing.group, from = lastShown.bottom, to = words.top, what = "cards to Show more")
        assertGap(expected = Spacing.section, from = words.bottom, to = rooms.top, what = "Show more to the next section")
    }

    @Test
    fun aRoomsHeadEndsWhereItsWordsEnd() {
        for (picture in listOf(null, ImageBitmap(width = PICTURE, height = PICTURE))) {
            measure(
                content = {
                    Box(Modifier.testTag(FIRST)) { RoomHero(name = TITLE, line = SUBTITLE, picture = picture) }
                },
            ) {
                val what = if (picture == null) "room head" else "room head on its picture"
                assertGap(expected = none, from = text(SUBTITLE).bottom, to = tagged(FIRST).bottom, what = what)
            }
        }
    }

    @Test
    fun everyTileKeepsItsFootAsFarFromItsNameAndItsEdge() = measure(
        content = {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.item)) {
                Box(Modifier.width(Sizes.tile)) { Tile(name = SLIDER_TILE, look = CardLook.Active, control = level) }
                Box(Modifier.width(Sizes.tile)) { Tile(name = WORDS_TILE, look = CardLook.Inactive, control = null) }
            }
        },
    ) {
        val withSlider = text(SLIDER_TILE)
        val withWords = text(WORDS_TILE)
        assertGap(expected = none, from = withSlider.bottom, to = withWords.bottom, what = "names across tiles")
        val value = text(level.level.valueText)
        val state = text(OFF)
        assertGap(expected = Spacing.related, from = withSlider.bottom, to = value.top, what = "name to slider")
        assertGap(expected = Spacing.related, from = withWords.bottom, to = state.top, what = "name to state")
        assertGap(expected = Spacing.inset, from = value.bottom, to = tagged(SLIDER_TILE).bottom, what = "slider to edge")
        assertGap(expected = Spacing.inset, from = state.bottom, to = tagged(WORDS_TILE).bottom, what = "state to edge")
        val slider = compose.onNode(hasLevel, useUnmergedTree = true).fetchSemanticsNode().span()
        assertGap(expected = none, from = value.middle, to = slider.middle, what = "slider on its line")
    }

    // Shows [content] on a phone, in the theme, and measures it.
    private fun measure(content: @Composable () -> Unit, check: () -> Unit) {
        Robolectric.buildActivity(ComponentActivity::class.java).use { controller ->
            val activity = controller.setup().get()
            density = activity.resources.displayMetrics.density
            activity.setContent { ZuhauseTheme { content() } }
            compose.waitForIdle()
            check()
        }
    }

    private var density = 1f

    private fun assertGap(expected: Dp, from: Float, to: Float, what: String) {
        val gap = (to - from) / density
        assertEquals("The gap of $what in dp", expected.value, gap, TOLERANCE)
    }

    // The words that say [text]: the kit's text, the first of the nodes that hold them, which all lie where it does.
    private fun text(text: String): Span =
        compose.onAllNodesWithText(text, useUnmergedTree = true).fetchSemanticsNodes().first().span()

    private fun tagged(tag: String): Span = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().span()

    // The bottom of the lowest words that end above [top], in pixels.
    private fun lowestWordsAbove(top: Float): Float =
        compose
            .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .map { it.span().bottom }
            .filter { it <= top }
            .max()

    // A node's top and bottom in the window, unclipped, in pixels.
    private class Span(val top: Float, val bottom: Float) {
        val middle: Float get() = (top + bottom) / 2
    }

    private fun SemanticsNode.span(): Span = Span(top = positionInRoot.y, bottom = positionInRoot.y + size.height)

    @Composable
    private fun Tile(name: String, look: CardLook, control: CardControl?) {
        DeviceCard(
            glyph = Glyph.Lights,
            name = name,
            status = OFF,
            look = look,
            action = CardAction.Tap(glyph = Glyph.Power, description = name, isSwitch = true, onTap = {}),
            onTap = {},
            control = control,
            modifier = Modifier.testTag(name),
        )
    }

    private val room =
        RoomSummary(
            id = RoomId("living"),
            name = "Wohnzimmer",
            floor = null,
            lights = emptyList(),
            lightsOn = 0,
            isLightPending = false,
            lightError = null,
            temperature = null,
            humidity = null,
            picture = null,
        )

    // Two rows of cards more than a section shows at first: it shows the first rows, the rest a tap away.
    private val cards =
        (1..Counts.sectionCards + 2).map { n ->
            val control = ControlId("switch.lamp_$n")
            val key = CardKey.OfControl(control)
            CardUiState(
                key = key,
                main = control,
                type = CardType.Switch,
                kind = null,
                name = "$WORDS_TILE $n",
                controls = listOf(control),
                state = ControlState.Switch(isOn = false),
                unit = null,
                capabilities = Capabilities(),
                isPending = false,
                error = null,
                roomName = null,
                subjects = listOf(LayoutKey.Card(key)),
            )
        }

    private val level =
        CardControl.Brightness(
            level = CardLevel(value = 0.7f, valueText = "70 %", onChange = {}, onChangeFinished = {}),
            isShown = true,
        )

    private val hasLevel = SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)
}

// No gap: two things on one line.
private val none = 0.dp

private const val TITLE = "Zuhause"
private const val SUBTITLE = "Sonntag, 6. Dez."
private const val FIRST = "first"
private const val SLIDER_TILE = "Deckenlicht"
private const val WORDS_TILE = "Stehlampe"
private const val OFF = "Aus"
private const val OWN = "Abends"
private const val PICTURE = 64

// Half a pixel at the phone's density: what rounding to whole pixels can take from a gap, in dp.
private const val TOLERANCE = 0.2f

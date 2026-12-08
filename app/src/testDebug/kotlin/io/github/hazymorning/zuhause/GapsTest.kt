package io.github.hazymorning.zuhause

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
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
import io.github.hazymorning.zuhause.design.control.SwitchBar
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.navigation.TitledList
import io.github.hazymorning.zuhause.design.now.NowChip
import io.github.hazymorning.zuhause.design.now.NowSlide
import io.github.hazymorning.zuhause.design.room.RoomHero
import io.github.hazymorning.zuhause.design.settings.Hint
import io.github.hazymorning.zuhause.design.settings.ListRow
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.settings.SettingsSection
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.ZuhauseTheme
import io.github.hazymorning.zuhause.edit.HomeEdit
import io.github.hazymorning.zuhause.feature.now.NowListShown
import io.github.hazymorning.zuhause.feature.now.NowListSpecimen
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
import io.github.hazymorning.zuhause.lights.LightsRoom
import io.github.hazymorning.zuhause.lights.LightsScreen
import io.github.hazymorning.zuhause.lights.LightsUiState
import io.github.hazymorning.zuhause.room.RoomSummary
import io.github.hazymorning.zuhause.search.SearchGroup
import io.github.hazymorning.zuhause.search.SearchScreen
import io.github.hazymorning.zuhause.search.SearchUiState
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
 * The gaps the design keeps everywhere, measured on what the screens are built of: a section stands [Spacing.section]
 * under the head over it, as under any other section, with a heading or without; a head ends where its words end; a
 * section stands as far under what is going on now at the end of Home's head, which is as tall as its disc in its inset
 * whatever it says; a section cut short ends with its words to show the rest, which stand [Spacing.group] under its
 * cards and [Spacing.section] over the next section, on every page that holds sections of cards alike; in edit mode the
 * place of a new section stands a section under the last section and over Reset; and every tile keeps its foot
 * [Spacing.line] under its name, as a card its second line under its first, and [Spacing.inset] over its edge, whatever
 * the foot shows. A row of what is going on now is as tall as its words, with what it offers [Spacing.item] under them,
 * and its list ends with "Dismiss all" [Spacing.group] under its rows; a switch in a group lies on the group's face as
 * its other rows do, and a hint stands [Spacing.heading] under the group. Each gap has one owner, so that two of them
 * never add up to one too wide.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w448dp-h997dp-xxhdpi")
class GapsTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    @Test
    fun aPagesFirstSectionStandsASectionUnderItsTitle() = measure(
        content = {
            TitledList(title = TITLE, subtitle = SUBTITLE, contentPadding = PaddingValues()) {
                item { Box(Modifier.fillMaxWidth().height(Sizes.tile).testTag(FIRST)) }
            }
        },
    ) {
        assertGap(expected = Spacing.section, from = text(SUBTITLE).bottom, to = tagged(FIRST).top, what = "large title")
    }

    @Test
    fun aPagesTitleAndButtonStandWhereARoomsDo() = measure(
        content = {
            Column {
                TitledList(
                    title = TITLE,
                    subtitle = SUBTITLE,
                    action = { Box(Modifier.size(Sizes.headerButton).testTag(ACTION)) },
                    contentPadding = PaddingValues(),
                    modifier = Modifier.height(PAGE),
                ) {
                    item { Box(Modifier.fillMaxWidth().height(Sizes.tile)) }
                }
                RoomHero(name = ROOM, hasButton = true)
            }
        },
    ) {
        // The button stands in the middle of a bar's least height, as a room's does.
        val button = tagged(ACTION)
        assertGap(expected = (Sizes.roomBar - Sizes.headerButton) / 2, from = 0f, to = button.top, what = "button")
        assertGap(expected = PAGE, from = text(TITLE).top, to = text(ROOM).top, what = "page title to room name")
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
    fun homesRoomsStandASectionUnderWhatIsGoingOnNowAtTheEndOfItsHead() {
        for (text in listOf(NOW_TEXT, null)) {
            measure(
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
                        headEnd = { Now(text) },
                    )
                },
            ) {
                val what = if (text == null) "with a title alone" else "with a title over a text"
                val now = tagged(TestTags.HOME_NOW)
                // As tall as its disc in its inset, whatever its slide says, so that the head keeps its height as it
                // turns.
                assertGap(expected = Spacing.inset * 2 + Sizes.nowDisc, from = now.top, to = now.bottom, what = what)
                val rooms = tagged(TestTags.room(room.id.value)).top
                val head = maxOf(now.bottom, lowestWordsAbove(rooms))
                assertGap(expected = Spacing.section, from = head, to = rooms, what = "Home's head $what")
            }
        }
    }

    @Test
    fun theNewSectionsPlaceStandsASectionUnderTheLastSectionAndOverReset() = measure(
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
                edit = HomeEdit(isEditing = true),
            )
        },
    ) {
        val resources = RuntimeEnvironment.getApplication().resources
        val rooms = tagged(TestTags.room(room.id.value))
        val place = tapped(resources.getString(R.string.edit_new_section))
        val reset = tapped(resources.getString(R.string.edit_reset_everything))
        assertGap(expected = Spacing.section, from = rooms.bottom, to = place.top, what = "last section to the place")
        assertGap(expected = Spacing.section, from = place.bottom, to = reset.top, what = "the place to Reset")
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
    fun everyPageCutsASectionShortAlike() {
        val one = listOf(card(n = 1, name = SLIDER_TILE))
        val other = listOf(card(n = 2, name = SLIDER_TILE))
        val pages: Map<String, @Composable () -> Unit> =
            mapOf(
                "Home" to {
                    HomeScreen(
                        state =
                        HomeUiState(
                            name = TITLE,
                            favourites = emptyList(),
                            rooms = emptyList(),
                            sections =
                            listOf(OWN to cards, SECOND to one, THIRD to other).map { (name, held) ->
                                HomeBlock(Section.Own(GroupId(name)), name = name, cards = held)
                            },
                        ),
                        onOpenRoom = {},
                        onSend = { _, _, _ -> },
                        contentPadding = PaddingValues(),
                    )
                },
                "Lights" to {
                    LightsScreen(
                        state =
                        LightsUiState(
                            listOf(OWN to cards, SECOND to one, THIRD to other).map { (name, held) ->
                                LightsRoom(summary = roomNamed(name), cards = held)
                            },
                        ),
                        onSend = { _, _, _ -> },
                        contentPadding = PaddingValues(),
                    )
                },
                "search" to {
                    SearchScreen(
                        query = TextFieldState(WORDS_TILE),
                        results =
                        SearchUiState(
                            groups =
                            listOf(OWN to cards, SECOND to one, THIRD to other).map { (name, held) ->
                                SearchGroup(room = roomNamed(name), cards = held)
                            },
                        ),
                        onOpenRoom = {},
                        onSend = { _, _, _ -> },
                        contentPadding = PaddingValues(),
                    )
                },
            )
        for ((page, content) in pages) {
            measure(content) {
                val hidden = cards.size - Counts.sectionCards
                val resources = RuntimeEnvironment.getApplication().resources
                val words = text(resources.getQuantityString(R.plurals.section_more, hidden, hidden))
                val lastShown = tagged(TestTags.card(cards[Counts.sectionCards - 1].main.value))
                assertGap(expected = Spacing.group, from = lastShown.bottom, to = words.top, what = "Show more on $page")
                val rest =
                    cards.drop(Counts.sectionCards).flatMap { card ->
                        compose
                            .onAllNodesWithTag(TestTags.card(card.main.value), useUnmergedTree = true)
                            .fetchSemanticsNodes()
                    }
                assertTrue("The rest of the cards on $page wait for a tap", rest.none { it.layoutInfo.isPlaced })
                // The next section stands as far under the words as one stands under the last row of another.
                val underCards = text(THIRD).top - tagged(TestTags.card(one.single().main.value)).bottom
                assertGap(
                    expected = (underCards / density).dp,
                    from = words.bottom,
                    to = text(SECOND).top,
                    what = "Show more to the next section on $page",
                )
            }
        }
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
    fun everyTileShowsItsStateAloneAndKeepsItsWordsAsFarFromItsEdge() = measure(
        content = {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.item)) {
                Box(Modifier.width(Sizes.tile)) {
                    Tile(name = SLIDER_TILE, status = level.level.valueText, look = CardLook.Active, control = level)
                }
                Box(Modifier.width(Sizes.tile)) {
                    Tile(name = WORDS_TILE, status = OFF, look = CardLook.Inactive, control = null)
                }
            }
        },
    ) {
        val withSlider = text(SLIDER_TILE)
        val withWords = text(WORDS_TILE)
        assertGap(expected = none, from = withSlider.bottom, to = withWords.bottom, what = "names across tiles")
        val on = text(level.level.valueText)
        val off = text(OFF)
        assertGap(expected = Spacing.line, from = withSlider.bottom, to = on.top, what = "name to state")
        assertGap(expected = Spacing.line, from = withWords.bottom, to = off.top, what = "name to state")
        assertGap(expected = Spacing.inset, from = on.bottom, to = tagged(SLIDER_TILE).bottom, what = "state to edge")
        assertGap(expected = Spacing.inset, from = off.bottom, to = tagged(WORDS_TILE).bottom, what = "state to edge")
        val sliders = compose.onAllNodes(hasLevel, useUnmergedTree = true).fetchSemanticsNodes()
        assertTrue("A tile's front holds no slider", sliders.isEmpty())
    }

    @Test
    fun aRowOfWhatIsGoingOnNowIsAsTallAsItsWordsAndTheListEndsWithDismissAllAGroupUnder() = measure(
        content = { NowListSpecimen(weather = null, shown = NowListShown.Several) },
    ) {
        val update = text(UPDATE_SAYS)
        val install = tapped(INSTALL)
        assertGap(expected = Spacing.row * 2, from = text(OPEN).bottom, to = text(LAUNDRY).top, what = "rows")
        assertGap(expected = Spacing.item, from = update.bottom, to = install.top, what = "update to Install")
        val battery = text(HALL_MOTION).top
        assertGap(expected = Spacing.row * 2, from = install.bottom, to = battery, what = "Install to the next row")
        val dismissAll = tapped(DISMISS_ALL).top
        assertGap(expected = Spacing.row + Spacing.group, from = text(LOW).bottom, to = dismissAll, what = "the end")
    }

    @Test
    @Config(qualifiers = "w448dp-h1600dp-xxhdpi")
    fun aSwitchInAGroupLiesOnItsFaceAsARowAndAHintStandsAHeadingUnderItsGroup() = measure(
        content = {
            TitledList(title = TITLE, contentPadding = PaddingValues()) {
                item {
                    SettingsSection(title = null) {
                        SettingsGroup(rows = listOf({ SwitchBar(label = WEATHER, isOn = true, onToggle = {}) }))
                    }
                }
                item {
                    SettingsSection(title = null) {
                        SettingsGroup(rows = listOf({ ListRow(title = UPDATES, detail = EVERYONE, isPlain = true) }))
                        Hint(HINT)
                    }
                }
            }
        },
    ) {
        val switch = compose.onAllNodesWithText(WEATHER, useUnmergedTree = true).fetchSemanticsNodes().first()
        val row = compose.onAllNodesWithText(UPDATES, useUnmergedTree = true).fetchSemanticsNodes().first()
        assertGap(expected = none, from = switch.positionInRoot.x, to = row.positionInRoot.x, what = "switch to row")
        val hint = text(HINT).top
        assertGap(expected = Spacing.row + Spacing.heading, from = text(EVERYONE).bottom, to = hint, what = "hint")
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

    // What a tap on the words [text] reaches: the face around them, which holds them as one.
    private fun tapped(text: String): Span = compose.onNodeWithText(text).fetchSemanticsNode().span()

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

    // What is going on now, as Home's head shows it at its end: a slide titled "Draußen" that says [text], or nothing.
    @Composable
    private fun Now(text: String?) {
        val slide =
            NowSlide(key = NOW, title = NOW_TITLE, text = text, glyph = Glyph.WeatherRainy, description = NOW_TITLE)
        NowChip(slide = slide, slides = listOf(slide), count = 0, onTurn = { _, _ -> }, onTap = {})
    }

    @Composable
    private fun Tile(name: String, status: String, look: CardLook, control: CardControl?) {
        DeviceCard(
            glyph = Glyph.Lights,
            name = name,
            status = status,
            look = look,
            action = CardAction.Tap(glyph = Glyph.Power, description = name, onTap = {}),
            onOpen = {},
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

    // A room by its [name].
    private fun roomNamed(name: String): RoomSummary = room.copy(id = RoomId(name), name = name)

    // One card more than a row of cards more than a section shows at first: it shows the first rows, the rest a tap
    // away.
    private val cards = (1..Counts.sectionCards + 2).map { n -> card(n = n, name = "$WORDS_TILE $n") }

    // A switch's card, the [n]th of its [name].
    private fun card(n: Int, name: String): CardUiState {
        val control = ControlId("switch.${name.lowercase().replace(' ', '_')}_$n")
        val key = CardKey.OfControl(control)
        return CardUiState(
            key = key,
            main = control,
            type = CardType.Switch,
            kind = null,
            name = name,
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
private const val ACTION = "action"
private const val ROOM = "Wohnzimmer"

// The height of a page over a room's head in one test, which measures the two alike.
private val PAGE = 400.dp
private const val SLIDER_TILE = "Deckenlicht"
private const val WORDS_TILE = "Stehlampe"
private const val OFF = "Aus"
private const val OWN = "Abends"
private const val SECOND = "Küche"
private const val THIRD = "Flur"
private const val PICTURE = 64
private const val NOW = "weather:now"
private const val NOW_TITLE = "Draußen"
private const val NOW_TEXT = "Regen · 5°"

// The words of the list of what is going on now and of its page, as the fixtures and the app's words in English say.
private const val OPEN = "Open"
private const val LAUNDRY = "Waschmaschine"
private const val UPDATE_SAYS = "Update 2026.12.0 available"
private const val INSTALL = "Install"
private const val HALL_MOTION = "Bewegungsmelder Flur"
private const val LOW = "12%"
private const val DISMISS_ALL = "Dismiss all"
private const val WEATHER = "Weather"
private const val UPDATES = "Updates"
private const val EVERYONE = "Everyone"
private const val HINT = "Home Assistant tells the rest."

// Half a pixel at the phone's density: what rounding to whole pixels can take from a gap, in dp.
private const val TOLERANCE = 0.2f

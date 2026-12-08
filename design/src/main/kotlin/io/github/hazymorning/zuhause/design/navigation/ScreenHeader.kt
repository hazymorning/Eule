package io.github.hazymorning.zuhause.design.navigation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.room.RoomChange
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.softEdge

/**
 * The bar over a page with a large title ([LargeTitle]): a tab, or a page one step down, such as the licences or all
 * favourites, where Back is the phone's own. At rest it is only the room above the large title and, at its end, the
 * page's one [action] where it has one, such as All off, in the middle of the large title and its subtitle, as [level]
 * keeps it. Once the title has gone up under it ([isTitleShown]), the bar comes in over what scrolls, under the status
 * bar and on the page's own ground: the page's [title] at its start, a step under the large one, over one quiet [line]
 * where given ([BarWords]), the action in the middle of the two, room under them before what scrolls ([Spacing.item]),
 * and a soft edge where that goes under. A room's bar ([RoomBar]) is laid out alike, so that every
 * page's head behaves as one. It takes up only the room above the large title, whatever it draws.
 */
@Composable
public fun TitleBar(
    title: String,
    isTitleShown: Boolean,
    modifier: Modifier = Modifier,
    line: String? = null,
    action: (@Composable () -> Unit)? = null,
    level: HeadLevel? = null,
) {
    val colours = Zuhause.colours
    val shown by animateFloatAsState(if (isTitleShown) 1f else 0f, Motion.state(), label = "title")
    val statusBar = WindowInsets.statusBars
    Column(
        modifier =
        modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                val bar = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
                val room = statusBar.getTop(this) + headInset.roundToPx()
                layout(bar.width, room) { bar.place(x = 0, y = 0) }
            },
    ) {
        BarRow(ground = { shown }, end = action, level = level) {
            BarWords(title = title, line = line, modifier = Modifier.graphicsLayer { alpha = shown })
        }
        Spacer(
            Modifier
                .fillMaxWidth()
                .height(Sizes.headFade)
                .graphicsLayer { alpha = shown }
                .background(softEdge(colours.bg)),
        )
    }
}

/**
 * The large title of a page under a [TitleBar], the first thing that scrolls under it: [title] large and bold over its
 * [subtitle], both on the page's margin, where every block under them starts, and as far under the status bar as every
 * head's title ([headInset], [titleInset]). Where the page has an action, the title ends short of it, and the action
 * keeps [level] with the title and its subtitle as one. It ends where its words end, as Home's head does ([tabHead]).
 */
@Composable
public fun LargeTitle(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    level: HeadLevel? = null,
) {
    val colours = Zuhause.colours
    val end = if (level != null) Spacing.page + Sizes.headerButton + Spacing.item else Spacing.page
    Column(modifier = modifier.fillMaxWidth().padding(start = Spacing.page, end = end).headWords(level)) {
        Text(
            text = title,
            style = Zuhause.type.display,
            colour = colours.textPrimary,
            maxLines = 2,
            modifier = Modifier.semantics { heading() },
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = Zuhause.type.body,
                colour = colours.textSecondary,
                maxLines = 2,
                modifier = Modifier.padding(top = Spacing.line),
            )
        }
    }
}

/**
 * The ground and margins of a head that stays on the page, as Home's, around what it holds: the canvas, under the
 * status bar, the page's margins at its sides and room over its title's line as every head's ([headInset]). It ends
 * where what it holds ends: the gap under a head is the list's under it, the one gap above every section
 * ([Spacing.section]), so a head keeps no room of its own under its words, which would add to that gap.
 */
@Composable
public fun Modifier.tabHead(): Modifier =
    fillMaxWidth()
        .background(Zuhause.colours.bg)
        .windowInsetsPadding(WindowInsets.statusBars)
        .padding(start = Spacing.page, end = Spacing.page, top = headInset)

/**
 * The top of a room, over its head, laid out as every page's bar ([TitleBar]). It has no back button, as Back is the
 * phone's own: only the room's [power] button at its end: in the accent while a light is on or music plays, grey (or
 * a dark face on the picture, while that lies under it: [isOnPicture] and not [isRevealed]) while the room is at rest;
 * a tap turns off all that is on, and while all is off it takes none. On the picture it stays at the top; where the
 * room has no picture and its name stands on the bar's line, it stands in the middle of the name and the line under
 * it, as [level] keeps it. Once the head has scrolled away ([isRevealed]) an opaque bar fades in behind it with the
 * room's [name] at its start, on the page's margin, and under the name one short [line], such as what the room
 * measures, the button in the middle of the two. Under them the bar keeps room before what scrolls
 * ([Spacing.item]). In edit mode a pencil stands in the button's place ([change]), which opens what changes the room
 * itself.
 */
@Composable
public fun RoomBar(
    name: String,
    isRevealed: Boolean,
    modifier: Modifier = Modifier,
    line: String? = null,
    isOnPicture: Boolean = false,
    power: HeadPower? = null,
    change: RoomChange? = null,
    level: HeadLevel? = null,
) {
    val reveal by animateFloatAsState(if (isRevealed) 1f else 0f, Motion.state(), label = "reveal")
    val onPicture = isOnPicture && !isRevealed
    val button: (@Composable () -> Unit)? =
        when {
            change != null -> {
                {
                    RoundButton(
                        glyph = Glyph.Edit,
                        description = change.description,
                        onTap = change.onChange,
                        tone = if (onPicture) RoundTone.PhotoDark else RoundTone.Quiet,
                        size = Sizes.headerButton,
                    )
                }
            }

            power != null -> {
                { HeadPowerButton(power = power, isOnPicture = onPicture) }
            }

            else -> null
        }
    BarRow(ground = { reveal }, modifier = modifier, end = button, level = level) {
        BarWords(title = name, line = line, modifier = Modifier.graphicsLayer { alpha = reveal })
    }
}

// A bar's row under the status bar, on the page's ground as far as [ground] says: [words] at its start, in the middle
// of the bar's least height ([Sizes.roomBar]), the line a head starts on ([headInset]), and growing down from its top
// where they are taller at a large size of type; [end] at its end, in the middle of the words, or as much lower as
// [level] says while the page's head lies beside it; and room under them ([Spacing.item]).
@Composable
private fun BarRow(
    ground: () -> Float,
    end: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    level: HeadLevel? = null,
    words: @Composable () -> Unit,
) {
    val colours = Zuhause.colours
    Box(modifier = modifier.fillMaxWidth()) {
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer { alpha = ground() }
                .background(colours.bg),
        )
        Row(
            modifier =
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(start = Spacing.page, end = Spacing.page, bottom = Spacing.item),
            horizontalArrangement = Arrangement.spacedBy(Spacing.item),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.weight(1f).heightIn(min = Sizes.roomBar).barWords(level),
                contentAlignment = Alignment.CenterStart,
            ) { words() }
            if (end != null) {
                Box(modifier = Modifier.levelWith(level)) { end() }
            }
        }
    }
}

// What a bar says at its start once the page's head has gone up under it: [title], a step under the large one, and
// under it one quiet [line] where it has one. The large title is the page's heading; these words only repeat it where
// it has gone, so TalkBack leaves them out.
@Composable
private fun BarWords(title: String, modifier: Modifier = Modifier, line: String? = null) {
    val colours = Zuhause.colours
    Column(modifier = modifier.clearAndSetSemantics { testTag = TestTags.BAR_WORDS }) {
        Text(text = title, style = Zuhause.type.headline, colour = colours.textPrimary, maxLines = 1)
        if (line != null) {
            Text(
                text = line,
                style = Zuhause.type.label,
                colour = colours.textSecondary,
                maxLines = 1,
                modifier = Modifier.padding(top = Spacing.line),
            )
        }
    }
}

/**
 * How far the line every head starts on stands under the status bar: as far as a [Sizes.headerButton] stands in the
 * middle of a bar's least height ([Sizes.roomBar]), so that a page's large title and a room's name start on the line
 * that the bar's words come in on once the page has scrolled, and that its buttons stand on beside words no taller
 * than the line ([HeadLevel]).
 */
public val headInset: Dp
    get() = (Sizes.roomBar - Sizes.headerButton) / 2

/**
 * How far a head's large title stands below the top of its line, the line a bar's buttons stand on ([headInset]): as
 * tall as the title's first line or a [Sizes.headerButton], whichever is taller, so that a title of one line and a
 * button meet in their middles. Every head keeps it, with buttons or without, so that a title stands at one height on
 * every screen.
 */
@Composable
public fun titleInset(): Dp = (titleLine() - displayLine()) / 2

@Composable
private fun titleLine(): Dp = maxOf(displayLine(), Sizes.headerButton)

@Composable
private fun displayLine(): Dp = with(LocalDensity.current) { Zuhause.type.display.lineHeight.toDp() }

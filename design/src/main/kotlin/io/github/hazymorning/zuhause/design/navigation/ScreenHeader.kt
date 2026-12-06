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
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.room.RoomChange
import io.github.hazymorning.zuhause.design.room.RoomPower
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.softEdge

/**
 * The bar of a page one step down, such as the licences or all favourites. It has no button: Back is the phone's own.
 * At rest it is only the room above the page's large title ([LargeTitle]), which starts where a tab's title does; once
 * that title has gone up ([isTitleShown]), the bar comes in over what scrolls, under the status bar and on the page's
 * own ground, with the page's [title] at its start ([BarWords]), room under it before what scrolls
 * ([Spacing.item]), and a soft edge where that goes under. It takes up only its room at rest, whatever it draws.
 */
@Composable
public fun TitleBar(title: String, isTitleShown: Boolean, modifier: Modifier = Modifier) {
    val colours = Zuhause.colours
    val shown by animateFloatAsState(if (isTitleShown) 1f else 0f, Motion.state(), label = "title")
    val statusBar = WindowInsets.statusBars
    Column(
        modifier =
        modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                val bar = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
                val room = statusBar.getTop(this) + Spacing.item.roundToPx()
                layout(bar.width, room) { bar.place(x = 0, y = 0) }
            }
            .graphicsLayer { alpha = shown },
    ) {
        Box(
            modifier =
            Modifier
                .fillMaxWidth()
                .background(colours.bg)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(start = Spacing.page, end = Spacing.page, bottom = Spacing.item)
                .heightIn(min = Sizes.roomBar),
            contentAlignment = Alignment.CenterStart,
        ) {
            BarWords(title = title)
        }
        Spacer(
            Modifier
                .fillMaxWidth()
                .height(Sizes.headFade)
                .background(softEdge(colours.bg)),
        )
    }
}

/**
 * The large title of a page one step down, the first thing that scrolls under its [TitleBar]: [title] large and bold
 * over its [subtitle], both on the page's margin, where every block under them starts, and as far under the status bar
 * as a tab's title. It ends where its words end, as a tab's head does ([tabHead]).
 */
@Composable
public fun LargeTitle(title: String, modifier: Modifier = Modifier, subtitle: String? = null) {
    val colours = Zuhause.colours
    Column(modifier = modifier.fillMaxWidth().padding(start = Spacing.page, end = Spacing.page, top = titleInset())) {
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
 * The ground and margins of a tab's head around what it holds: the canvas, under the status bar, the page's margins at
 * its sides and [Spacing.item] over its title's line. It ends where what it holds ends: the gap under a head is the
 * list's under it, the one gap above every section ([Spacing.section]), so a head keeps no room of its own under its
 * words, which would add to that gap.
 */
@Composable
public fun Modifier.tabHead(): Modifier =
    fillMaxWidth()
        .background(Zuhause.colours.bg)
        .windowInsetsPadding(WindowInsets.statusBars)
        .padding(start = Spacing.page, end = Spacing.page, top = Spacing.item)

/**
 * The opaque head of a tab ([tabHead]): its [title] large and bold, a [subtitle] that counts what matters ("22 of 37
 * on"), and its one [action] at the end, at the title's height, such as All off.
 */
@Composable
public fun TabHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    action: (@Composable () -> Unit)? = null,
) {
    val colours = Zuhause.colours
    Row(
        modifier = modifier.tabHead(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(Spacing.item),
    ) {
        Column(modifier = Modifier.weight(1f).padding(top = titleInset())) {
            Text(
                text = title,
                style = Zuhause.type.display,
                colour = colours.textPrimary,
                maxLines = 1,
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
        if (action != null) OnTitleLine(content = action)
    }
}

/**
 * The top of a room, over its head. It has no back button, as Back is the phone's own: only the room's [power] button
 * at its end, which stays in its place: in the accent while a light is on or music plays, grey (or a dark disc on the
 * picture, while that lies under it: [isOnPicture] and not [isRevealed]) while the room is at rest; a tap turns off
 * all that is on, and while all is off it takes none. Once the head has scrolled away ([isRevealed]) an opaque bar
 * fades in behind it with the room's [name] at its start, on the page's margin, as a [TitleBar] shows its page's
 * title, and under the name one short [line], such as what the room measures: the two weigh against the button on
 * its centre line. Under them the bar keeps room before what scrolls ([Spacing.item]). In edit mode a pencil stands in
 * the button's place ([change]), which opens what changes the room itself.
 */
@Composable
public fun RoomBar(
    name: String,
    isRevealed: Boolean,
    modifier: Modifier = Modifier,
    line: String? = null,
    isOnPicture: Boolean = false,
    power: RoomPower? = null,
    change: RoomChange? = null,
) {
    val colours = Zuhause.colours
    val reveal by animateFloatAsState(if (isRevealed) 1f else 0f, Motion.state(), label = "reveal")
    Box(modifier = modifier.fillMaxWidth()) {
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer { alpha = reveal }
                .background(colours.bg),
        )
        Row(
            modifier =
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(start = Spacing.page, end = Spacing.page, bottom = Spacing.item)
                .heightIn(min = Sizes.roomBar),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.item),
        ) {
            BarWords(title = name, line = line, modifier = Modifier.weight(1f).graphicsLayer { alpha = reveal })
            val onPicture = isOnPicture && !isRevealed
            if (change != null) {
                RoundButton(
                    glyph = Glyph.Edit,
                    description = change.description,
                    onTap = change.onChange,
                    tone = if (onPicture) RoundTone.PhotoDark else RoundTone.Quiet,
                    size = Sizes.headerButton,
                )
            } else if (power != null) {
                RoundButton(
                    glyph = Glyph.Power,
                    description = power.description,
                    onTap = power.onTurnOff,
                    tone =
                    when {
                        power.isActive -> RoundTone.On
                        onPicture -> RoundTone.PhotoDark
                        else -> RoundTone.Off
                    },
                    size = Sizes.headerButton,
                    isPending = power.isPending,
                    state = power.state,
                )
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
    Column(modifier = modifier.clearAndSetSemantics {}) {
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
 * [content], a head's buttons, in the middle of its large title's first line, so that a button beside the title stands
 * at its height, whatever lies under the title.
 */
@Composable
public fun OnTitleLine(content: @Composable () -> Unit) {
    Box(modifier = Modifier.heightIn(min = titleLine()), contentAlignment = Alignment.Center) { content() }
}

/**
 * How far a head's large title stands below the top of its line, the line a head's buttons stand on: as tall as the
 * title's first line or a [Sizes.headerButton], whichever is taller, so that the two meet in their middles. Every head
 * keeps it, with buttons or without, so that a title stands at one height on every screen.
 */
@Composable
public fun titleInset(): Dp = (titleLine() - displayLine()) / 2

@Composable
private fun titleLine(): Dp = maxOf(displayLine(), Sizes.headerButton)

@Composable
private fun displayLine(): Dp = with(LocalDensity.current) { Zuhause.type.display.lineHeight.toDp() }

package io.github.hazymorning.zuhause.design.navigation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.room.RoomPower
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * The bar of a page one step down, such as Settings or all favourites, which stays at the top while the page scrolls
 * under it: back at the start, on the page's margin as every block under it starts there, and in the middle the page's
 * [title] small, once its large title ([LargeTitle]) has gone up under the bar ([isTitleShown]). Its ground is the
 * page's own.
 */
@Composable
public fun BackBar(title: String, isTitleShown: Boolean, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val colours = Zuhause.colours
    val shown by animateFloatAsState(if (isTitleShown) 1f else 0f, Motion.state(), label = "title")
    BarRow(
        modifier = modifier.background(colours.bg),
        start = { BackButton(onBack = onBack, tone = RoundTone.Quiet) },
        middle = {
            // The large title is the page's heading; this one only repeats it where it has gone.
            Text(
                text = title,
                style = Zuhause.type.heading,
                colour = colours.textPrimary,
                maxLines = 1,
                modifier = Modifier.graphicsLayer { alpha = shown }.clearAndSetSemantics {},
            )
        },
    )
}

/**
 * The large title of a page one step down, the first thing that scrolls under its [BackBar]: [title] large and bold
 * over its [subtitle], both on the page's margin, where the back button above them and every block under them start.
 */
@Composable
public fun LargeTitle(title: String, modifier: Modifier = Modifier, subtitle: String? = null) {
    val colours = Zuhause.colours
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = Spacing.page)) {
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
                modifier = Modifier.padding(top = Spacing.xs),
            )
        }
    }
}

/**
 * The opaque head of a tab: its [title] large and bold, a [subtitle] that counts what matters ("22 of 37 on"), and its
 * one [action] at the end, at the title's height, such as All off. A tab is a place, not a step, so it has no back
 * button.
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
        modifier =
        modifier
            .fillMaxWidth()
            .background(colours.bg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = Spacing.page, end = Spacing.page, top = Spacing.m, bottom = Spacing.l),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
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
                    modifier = Modifier.padding(top = Spacing.xs),
                )
            }
        }
        if (action != null) OnTitleLine(content = action)
    }
}

/**
 * The top of a room, over its head: the back button at the start, a solid dark disc while the room's picture lies
 * under it ([isOnPicture] and not [isRevealed]), and at the end the room's [power] button, which stays in its place: in
 * the accent while a light is on or music plays, grey (or dark on the picture) while the room is at rest; a tap turns
 * off all that is on, and while all is off it takes none. Once the head has scrolled away ([isRevealed]) an opaque bar
 * fades in behind them with the room's [name] in the middle, as a [BackBar] shows its page's title.
 */
@Composable
public fun RoomBar(
    name: String,
    onBack: () -> Unit,
    isRevealed: Boolean,
    modifier: Modifier = Modifier,
    isOnPicture: Boolean = false,
    power: RoomPower? = null,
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
        BarRow(
            start = {
                BackButton(
                    onBack = onBack,
                    tone = if (isOnPicture && !isRevealed) RoundTone.PhotoDark else RoundTone.Quiet,
                )
            },
            middle = {
                Text(
                    text = name,
                    style = Zuhause.type.heading,
                    colour = colours.textPrimary,
                    maxLines = 1,
                    modifier = Modifier.graphicsLayer { alpha = reveal },
                )
            },
            end = {
                if (power != null) {
                    RoundButton(
                        glyph = Glyph.Power,
                        description = power.description,
                        onTap = power.onTurnOff,
                        tone =
                        when {
                            power.isActive -> RoundTone.On
                            isOnPicture && !isRevealed -> RoundTone.PhotoDark
                            else -> RoundTone.Off
                        },
                        size = Sizes.headerButton,
                        isPending = power.isPending,
                        state = power.state,
                    )
                }
            },
        )
    }
}

@Composable
private fun BackButton(onBack: () -> Unit, tone: RoundTone) {
    RoundButton(
        glyph = Glyph.ChevronLeft,
        description = stringResource(R.string.control_back),
        onTap = onBack,
        tone = tone,
        size = Sizes.headerButton,
    )
}

/**
 * A bar under the status bar, [Sizes.roomBar] high, its buttons on the page's margins: [start] at the start, [end] at
 * the end, and [middle] in the very middle of the screen, however wide the buttons on either side, kept clear of them.
 */
@Composable
private fun BarRow(
    start: @Composable () -> Unit,
    middle: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    end: @Composable () -> Unit = {},
) {
    Layout(
        contents = listOf(start, middle, end),
        modifier =
        modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .height(Sizes.roomBar)
            .padding(horizontal = Spacing.page),
    ) { (starts, middles, ends), constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val first = starts.map { it.measure(loose) }
        val last = ends.map { it.measure(loose) }
        val side = maxOf(first.sumOf { it.width }, last.sumOf { it.width })
        val room = (constraints.maxWidth - 2 * (side + Spacing.m.roundToPx())).coerceAtLeast(0)
        val centre = middles.map { it.measure(loose.copy(maxWidth = room)) }
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        layout(width, height) {
            var x = 0
            first.forEach { placeable ->
                placeable.place(x, (height - placeable.height) / 2)
                x += placeable.width
            }
            var to = width
            last.asReversed().forEach { placeable ->
                to -= placeable.width
                placeable.place(to, (height - placeable.height) / 2)
            }
            centre.forEach { placeable ->
                placeable.place((width - placeable.width) / 2, (height - placeable.height) / 2)
            }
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

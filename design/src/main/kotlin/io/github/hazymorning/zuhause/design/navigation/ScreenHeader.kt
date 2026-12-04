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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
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
 * The opaque head of a sub view, such as Settings: back, then its [title] large and bold over its [subtitle], and
 * [content], its actions, at the end; back and the actions stand level with the title's first line. What scrolls goes
 * under it, never through it.
 */
@Composable
public fun ScreenHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    content: (@Composable () -> Unit)? = null,
) {
    val colours = Zuhause.colours
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .background(colours.bg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = Spacing.l, end = Spacing.page, top = Spacing.m, bottom = Spacing.l),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        OnTitleLine {
            RoundButton(
                glyph = Glyph.ChevronLeft,
                description = stringResource(R.string.control_back),
                onTap = onBack,
                tone = RoundTone.Quiet,
                size = Sizes.headerButton,
            )
        }
        Column(modifier = Modifier.weight(1f).padding(top = titleInset())) {
            Text(
                text = title,
                style = Zuhause.type.display,
                colour = colours.textPrimary,
                maxLines = 2,
                modifier = Modifier.semantics { heading() },
            )
            if (subtitle != null) {
                Text(text = subtitle, style = Zuhause.type.body, colour = colours.textSecondary, maxLines = 2)
            }
        }
        if (content != null) {
            OnTitleLine { Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) { content() } }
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
 * fades in behind them with the room's [name].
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
        Row(
            modifier =
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .height(Sizes.roomBar)
                .padding(start = Spacing.l, end = Spacing.page),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            RoundButton(
                glyph = Glyph.ChevronLeft,
                description = stringResource(R.string.control_back),
                onTap = onBack,
                tone = if (isOnPicture && !isRevealed) RoundTone.PhotoDark else RoundTone.Quiet,
                size = Sizes.headerButton,
            )
            Text(
                text = name,
                style = Zuhause.type.heading,
                colour = colours.textPrimary,
                maxLines = 1,
                modifier = Modifier.weight(1f).graphicsLayer { alpha = reveal },
            )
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

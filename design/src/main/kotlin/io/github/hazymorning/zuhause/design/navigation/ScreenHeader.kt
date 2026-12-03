package io.github.hazymorning.zuhause.design.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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
import io.github.hazymorning.zuhause.design.theme.hairline

/**
 * The opaque head of a sub view, such as Settings: back, then its [title] large and bold over its [subtitle], and
 * [content], its actions, at the end. What scrolls goes under it, never through it.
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
            .background(colours.canvas)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = Spacing.l, end = Spacing.page, top = Spacing.m, bottom = Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        RoundButton(
            glyph = Glyph.ChevronLeft,
            description = stringResource(R.string.control_back),
            onTap = onBack,
            tone = RoundTone.Quiet,
            size = Sizes.button,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = Zuhause.type.display,
                colour = colours.ink,
                maxLines = 2,
                modifier = Modifier.semantics { heading() },
            )
            if (subtitle != null) {
                Text(text = subtitle, style = Zuhause.type.body, colour = colours.inkSecondary, maxLines = 2)
            }
        }
        if (content != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) { content() }
        }
    }
}

/**
 * The opaque head of a tab: its [title] large and bold, a [subtitle] that counts what matters ("22 of 37 on"), and its
 * one [action] at the end, such as All off. A tab is a place, not a step, so it has no back button.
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
            .background(colours.canvas)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = Spacing.page, end = Spacing.page, top = Spacing.m, bottom = Spacing.l),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = Zuhause.type.display,
                colour = colours.ink,
                maxLines = 1,
                modifier = Modifier.semantics { heading() },
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = Zuhause.type.body,
                    colour = colours.inkSecondary,
                    maxLines = 2,
                    modifier = Modifier.padding(top = Spacing.xs),
                )
            }
        }
        action?.invoke()
    }
}

/**
 * The top of a room, over its head: the back button at the start, dark glass while the room's picture lies under it
 * ([isOnPicture] and not [isRevealed]), and at the end, while anything in the room is on, the [power] button in the
 * accent, which turns it all off; it fades in as something comes on and out once all is off. Both always take a tap.
 * Once the head has scrolled away ([isRevealed]) an opaque bar fades in behind them with the room's [name].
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
    // The button keeps what it last showed while it fades out.
    val shown = remember { mutableStateOf(power) }
    if (power != null) shown.value = power
    Box(modifier = modifier.fillMaxWidth()) {
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer { alpha = reveal }
                .background(colours.canvas)
                .hairline(colours.hairline, isTop = false),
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
                tone = if (isOnPicture && !isRevealed) RoundTone.Photo else RoundTone.Quiet,
                size = Sizes.button,
            )
            Text(
                text = name,
                style = Zuhause.type.heading,
                colour = colours.ink,
                maxLines = 1,
                modifier = Modifier.weight(1f).graphicsLayer { alpha = reveal },
            )
            AnimatedVisibility(visible = power != null, enter = fadeIn(Motion.fade()), exit = fadeOut(Motion.fade())) {
                shown.value?.let { last ->
                    RoundButton(
                        glyph = Glyph.Power,
                        description = last.description,
                        onTap = last.onTurnOff,
                        tone = RoundTone.On,
                        size = Sizes.button,
                        isPending = last.isPending,
                    )
                }
            }
        }
    }
}

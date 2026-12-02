package io.github.hazymorning.zuhause.design.navigation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.room.RoomLight
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.hairline

/**
 * The frosted header that stays over a sub view's scrolling cards: back, [title], [subtitle] and
 * [content], the header's actions at its end. While not [isRevealed] it is see-through and empty;
 * it slides in on a spring once the screen has scrolled far enough, as a room's header does under
 * its hero.
 */
@Composable
public fun ScreenHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    isRevealed: Boolean = true,
    content: (@Composable () -> Unit)? = null,
) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    val reveal by animateFloatAsState(if (isRevealed) 1f else 0f, Motion.state(), label = "reveal")
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = reveal }
            .then(if (isRevealed) Modifier else Modifier.clearAndSetSemantics {})
            .background(colours.bar)
            .hairline(colours.divider, isTop = false)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = Spacing.page, vertical = Spacing.headerVertical),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.headerTitle),
    ) {
        RoundButton(
            glyph = Glyph.Back,
            description = stringResource(R.string.control_back),
            onTap = onBack,
            tone = RoundTone.Muted,
            size = Sizes.header,
            isEnabled = isRevealed,
        )
        Column(
            modifier =
            Modifier.weight(1f).graphicsLayer {
                translationY = (1 - reveal) * Spacing.headerVertical.toPx()
            },
        ) {
            Text(
                text = title,
                style = type.title,
                colour = colours.ink,
                maxLines = 2,
                modifier = Modifier.semantics { heading() },
            )
            if (subtitle != null) Text(text = subtitle, style = type.subtitle, colour = colours.inkMuted, maxLines = 2)
        }
        if (content != null) {
            Row(
                modifier = Modifier.graphicsLayer { translationY = (1 - reveal) * Spacing.headerVertical.toPx() },
                horizontalArrangement = Arrangement.spacedBy(Spacing.buttons),
            ) { content() }
        }
    }
}

/** A room's header: its [name] and light switch slide in once the hero has scrolled away. */
@Composable
public fun RoomHeader(
    name: String,
    onBack: () -> Unit,
    isRevealed: Boolean,
    modifier: Modifier = Modifier,
    light: RoomLight? = null,
) {
    ScreenHeader(
        title = name,
        onBack = onBack,
        isRevealed = isRevealed,
        modifier = modifier,
        content =
        light?.let { switch ->
            {
                RoundButton(
                    glyph = Glyph.LightFloor,
                    description = switch.description,
                    onTap = switch.onToggle,
                    tone = if (switch.isOn) RoundTone.On else RoundTone.Muted,
                    size = Sizes.header,
                    isPending = switch.isPending,
                    isEnabled = isRevealed,
                )
            }
        },
    )
}

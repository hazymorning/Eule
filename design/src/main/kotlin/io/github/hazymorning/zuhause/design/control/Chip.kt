package io.github.hazymorning.zuhause.design.control

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * A short action as a rounded label, such as "Check" for updates; made taller, its label stays in its middle. A new
 * [tone], as a chip that is chosen now, comes on softly.
 */
@Composable
public fun Chip(text: String, onTap: () -> Unit, modifier: Modifier = Modifier, tone: ChipTone = ChipTone.Quiet) {
    val colours = Zuhause.colours
    val shape = RoundedCornerShape(Radii.control)
    val (face, ink) =
        when (tone) {
            ChipTone.Quiet -> Zuhause.controlFace to colours.textPrimary
            ChipTone.Solid -> colours.accent to colours.onAccent
            ChipTone.Inverted -> colours.textPrimary to colours.bg
        }
    val background by animateColorAsState(face, Motion.state(), label = "chip")
    val content by animateColorAsState(ink, Motion.state(), label = "chipInk")
    Text(
        text = text,
        style = Zuhause.type.label,
        colour = content,
        maxLines = 1,
        modifier =
        modifier
            .tappable(onTap = onTap)
            .background(color = background, shape = shape)
            .padding(Spacing.pill)
            .wrapContentHeight(),
    )
}

/**
 * A text action: beside a section's or a tab's title in the secondary ink ([isMuted]), whatever it does ("All", "All
 * off"), so that the title stays the one strong thing on its line and every heading's action looks alike; in a row or
 * a note in the primary ink. A text is never in the accent. Its words sit flush with the line they end on; its touch
 * area reaches past them on both sides, a part's gap ([Spacing.related]), and fills the height of a section's title
 * row.
 */
@Composable
public fun TextLink(text: String, onTap: () -> Unit, modifier: Modifier = Modifier, isMuted: Boolean = false) {
    val colours = Zuhause.colours
    Text(
        text = text,
        style = Zuhause.type.label,
        colour = if (isMuted) colours.textSecondary else colours.textPrimary,
        maxLines = 1,
        modifier =
        modifier
            .offset(x = Spacing.related)
            .heightIn(min = Sizes.titleRow)
            .tappable(onTap = onTap)
            .wrapContentHeight()
            .padding(horizontal = Spacing.related),
    )
}

/**
 * A quiet text under a list cut short, such as "Show 3 more", that unfolds the rest, and once they show folds them back
 * ("Show fewer"); the one fades into the other. Its words start where the page's cards and headings start, at its
 * margin ([Spacing.page]). It ends the list rather than being another row of it: its words stand twice the cards' own
 * gap under them ([Spacing.group]), and it ends where they end, so that the section's gap follows its words as it
 * follows the last row of any other section. Its touch reaches an inset past its words on both sides and, as tall as a
 * touch target, into the gaps over and under them, where nothing else takes a touch; it takes no room for that.
 */
@Composable
public fun FoldLink(text: String, onTap: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        // The words' own inset of touch before them lies in the page's margin.
        modifier = modifier.fillMaxWidth().padding(top = Spacing.group, start = Spacing.page - Spacing.inset),
        contentAlignment = Alignment.CenterStart,
    ) {
        AnimatedContent(
            targetState = text,
            modifier = Modifier.tappable(onTap = onTap),
            transitionSpec = {
                fadeIn(Motion.fade()) togetherWith fadeOut(Motion.fade()) using
                    SizeTransform(clip = false) { _, _ -> Motion.fold }
            },
            contentAlignment = Alignment.CenterStart,
            label = "fold",
        ) { words ->
            Text(
                text = words,
                style = Zuhause.type.label,
                colour = Zuhause.colours.textSecondary,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = Spacing.inset).wrapContentHeight(),
            )
        }
    }
}

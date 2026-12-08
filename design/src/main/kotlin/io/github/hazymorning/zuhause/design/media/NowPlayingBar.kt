package io.github.hazymorning.zuhause.design.media

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.card.CardAction
import io.github.hazymorning.zuhause.design.card.IconOrCover
import io.github.hazymorning.zuhause.design.control.Chip
import io.github.hazymorning.zuhause.design.control.ChipTone
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.OnSurface
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.tappable
import io.github.hazymorning.zuhause.design.theme.translucentFace
import kotlinx.coroutines.launch

/**
 * The player docked on top of the bottom navigation while something plays and the screen does not show it already,
 * across the screen's width. Its face is a shade off the navigation's, and what scrolls under it shows through it
 * blurred, so that it reads as a layer of its own. It holds one row ([NowPlayingRow]) for each music that plays, known
 * by its [keys], the one shown first first; [row] draws each. Where more than one plays, chips under the row name each
 * ([names]), from the bar's margin under the icon, the one shown solid: a tap on a chip shows its music, and so does a
 * sideways swipe on the row, to the next or the one before. Music that starts shows at once. The chips keep the dock's
 * room under the row, as the row keeps it above itself and the bar under the chips ([Sizes.navigationInset]).
 */
@Composable
public fun NowPlayingBar(
    keys: List<Any>,
    names: List<String>,
    modifier: Modifier = Modifier,
    row: @Composable (index: Int) -> Unit,
) {
    val colours = Zuhause.colours
    val pager = rememberPagerState { keys.size }
    val scope = rememberCoroutineScope()
    // The music the bar showed last time; what plays now and was not among it has just started.
    val known = remember { keys.toMutableSet() }
    LaunchedEffect(keys) {
        val started = keys.indexOfFirst { it !in known }
        known.clear()
        known.addAll(keys)
        if (started >= 0) pager.animateScrollToPage(started)
    }
    OnSurface {
        Column(
            modifier =
            modifier
                .fillMaxWidth()
                .animateContentSize(Motion.fold)
                .translucentFace(tone = colours.dock, opacity = Alphas.dock),
        ) {
            HorizontalPager(state = pager, key = { keys[it] }, verticalAlignment = Alignment.Top) { page -> row(page) }
            if (keys.size > 1) {
                Chips(
                    names = names,
                    shown = pager.targetPage,
                    onShow = { page -> scope.launch { pager.animateScrollToPage(page) } },
                )
            }
        }
    }
}

/**
 * One music of the docked player ([NowPlayingBar]): its [cover], or else the player's [glyph] on a card's icon, in the
 * accent while it plays; [title] over [detail]; and play or pause, with the next track after it ([onNext]), or on a TV
 * ([steps]) between the arrows left ([onPrevious]) and right; the bar has no room for a track back. Play is a disc as
 * tall as the icon, and a step stands without a disc, its glyph in the middle of a touch as large as the disc, so it
 * stands as close to play as play to the words. The row keeps the page's margin at its ends, past the touch of whatever
 * is last, and the dock's room above and under it. A tap opens the player ([onTap]).
 */
@Composable
public fun NowPlayingRow(
    title: String,
    detail: String,
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    cover: ImageBitmap? = null,
    glyph: Glyph = Glyph.Speaker,
    steps: PlayerSteps = PlayerSteps.Tracks,
    onPrevious: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null,
) {
    val colours = Zuhause.colours
    val back = onPrevious.takeIf { steps == PlayerSteps.Arrows }
    val (previous, next) = stepActions(steps = steps, onPrevious = back, onNext = onNext)
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .tappable(onTap = onTap)
            .padding(horizontal = Spacing.page, vertical = Sizes.navigationInset),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.item),
    ) {
        IconOrCover(glyph = glyph, cover = cover, isOn = isPlaying)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.line)) {
            Text(text = title, style = Zuhause.type.heading, colour = colours.textPrimary, maxLines = 1)
            Text(text = detail, style = Zuhause.type.label, colour = colours.textSecondary, maxLines = 1)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            previous?.let { Step(it) }
            PlayPause(isPlaying = isPlaying, onPlayPause = onPlayPause, size = Sizes.action)
            next?.let { Step(it) }
        }
    }
}

// A step beside the bar's play, without a disc.
@Composable
private fun Step(step: CardAction.Tap) {
    RoundButton(glyph = step.glyph, description = step.description, onTap = step.onTap, tone = RoundTone.Clear)
}

// The chips that choose the music the bar shows, one for each, in a line that scrolls where they are more than its
// width, from the page's margin; the chip of the music shown ([shown]) is solid.
@Composable
private fun Chips(names: List<String>, shown: Int, onShow: (Int) -> Unit) {
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(start = Spacing.page, end = Spacing.page, bottom = Sizes.navigationInset),
        horizontalArrangement = Arrangement.spacedBy(Spacing.related),
    ) {
        names.forEachIndexed { index, name ->
            val isShown = index == shown
            Chip(
                text = name,
                onTap = { onShow(index) },
                tone = if (isShown) ChipTone.Solid else ChipTone.Quiet,
                modifier = Modifier.semantics { selected = isShown },
            )
        }
    }
}

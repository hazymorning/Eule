package io.github.hazymorning.zuhause.design.media

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.LayoutDirection
import io.github.hazymorning.zuhause.design.card.CardAction
import io.github.hazymorning.zuhause.design.card.IconOrCover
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
import kotlin.math.abs

/**
 * The player docked on top of the bottom navigation while something plays and the screen does not show it already,
 * across the screen's width. Its face is a shade off the navigation's, and what scrolls under it shows through it
 * blurred, so that it reads as a layer of its own. It holds one row ([NowPlayingRow]) for each music that plays, known
 * by its [keys], the one shown first first; [row] draws each. A sideways swipe on the row shows the next music, or the
 * one before, and music that starts shows at once. Where more than one plays, a row of dots in the middle of the bar's
 * top tells how many and which of them shows ([Dots]); they lie in the room the dock keeps above the row, so that the
 * bar stays as tall however many play.
 */
@Composable
public fun NowPlayingBar(keys: List<Any>, modifier: Modifier = Modifier, row: @Composable (index: Int) -> Unit) {
    val colours = Zuhause.colours
    val pager = rememberPagerState { keys.size }
    // The music the bar showed last time; what plays now and was not among it has just started.
    val known = remember { keys.toMutableSet() }
    LaunchedEffect(keys) {
        val started = keys.indexOfFirst { it !in known }
        known.clear()
        known.addAll(keys)
        if (started >= 0) pager.animateScrollToPage(started)
    }
    OnSurface {
        Box(
            modifier =
            modifier
                .fillMaxWidth()
                .animateContentSize(Motion.fold)
                .translucentFace(tone = colours.dock, opacity = Alphas.dock),
        ) {
            HorizontalPager(state = pager, key = { keys[it] }, verticalAlignment = Alignment.Top) { page -> row(page) }
            if (keys.size > 1) {
                Dots(
                    count = keys.size,
                    shown = { pager.currentPage + pager.currentPageOffsetFraction },
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
        }
    }
}

/**
 * One music of the docked player ([NowPlayingBar]): its [cover], or else the player's [glyph] on a card's icon, in the
 * accent while it plays; [title] over [detail]; and play or pause, with the next track after it ([onNext]), or on a TV
 * ([steps]) between the arrows left ([onPrevious]) and right; the bar has no room for a track back. Play is a key as
 * tall as the icon, and a step stands without a face, its glyph in the middle of a touch as large as the key, so it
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

// A step beside the bar's play, without a face.
@Composable
private fun Step(step: CardAction.Tap) {
    RoundButton(glyph = step.glyph, description = step.description, onTap = step.onTap, tone = RoundTone.Clear)
}

// The dots over the bar's row, in the middle of its width and of the room the dock keeps above the row: one for each
// music, [Sizes.pageDot] across and [Spacing.related] apart, from the start of the line as the pages lie. The dot of the
// music shown is lit, the others lie in the track's tone; [shown] is the page the bar stands on, with how far a swipe
// has taken it towards the next, so that the light passes from dot to dot with the finger. They only tell, and take no
// touch: the row under them keeps its swipe.
@Composable
private fun Dots(count: Int, shown: () -> Float, modifier: Modifier) {
    val colours = Zuhause.colours
    val dot = Sizes.pageDot
    val gap = Spacing.related
    Spacer(
        modifier =
        modifier
            .padding(top = (Sizes.navigationInset - dot) / 2)
            .size(width = dot * count + gap * (count - 1), height = dot)
            .drawBehind {
                val radius = size.height / 2
                val step = size.height + gap.toPx()
                val at = shown()
                repeat(count) { index ->
                    val start = radius + index * step
                    val x = if (layoutDirection == LayoutDirection.Rtl) size.width - start else start
                    val lit = (1f - abs(at - index)).coerceIn(0f, 1f)
                    drawCircle(
                        color = lerp(colours.track, colours.textSecondary, lit),
                        radius = radius,
                        center = Offset(x, radius),
                    )
                }
            },
    )
}

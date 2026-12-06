package io.github.hazymorning.zuhause.edit

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.Timing
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.state.StatusNote
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Spacing
import kotlinx.coroutines.delay

/** What Undo took back: the [step], and the [turn] it was, so that the same kind of step twice is told twice. */
data class Undone(val step: EditStep, val turn: Int)

/**
 * The quiet note over the dock after Undo in edit mode: what it took back ([undone]), so that a step taken back on
 * another page does not go unseen. It leaves by itself ([onGone]), later where the phone asks notes to stay, as with
 * TalkBack, which says it as it comes.
 */
@Composable
fun UndoneNote(undone: Undone?, onGone: () -> Unit, modifier: Modifier = Modifier) {
    val accessibility = LocalAccessibilityManager.current
    val gone by rememberUpdatedState(onGone)
    LaunchedEffect(undone) {
        if (undone != null) {
            val dwell = Timing.noteDwell.inWholeMilliseconds
            val asked =
                accessibility?.calculateRecommendedTimeoutMillis(
                    originalTimeoutMillis = dwell,
                    containsText = true,
                )
            delay(asked ?: dwell)
            gone()
        }
    }
    AnimatedContent(
        targetState = undone?.step,
        modifier = modifier,
        transitionSpec = {
            slideInVertically(Motion.slide) { it } + fadeIn(Motion.fade()) togetherWith fadeOut(Motion.fade()) using
                SizeTransform { _, _ -> Motion.fold }
        },
        label = "undone",
    ) { shown ->
        if (shown != null) {
            StatusNote(
                text = stringResource(shown.words),
                glyph = Glyph.Undo,
                modifier = Modifier.padding(bottom = Spacing.related),
            )
        }
    }
}

private val EditStep.words: Int
    get() =
        when (this) {
            EditStep.Removed -> R.string.edit_undone_removed
            EditStep.Added -> R.string.edit_undone_added
            EditStep.Moved -> R.string.edit_undone_moved
            EditStep.Sized -> R.string.edit_undone_sized
            EditStep.Renamed -> R.string.edit_undone_renamed
            EditStep.Glyph -> R.string.edit_undone_glyph
            EditStep.Form -> R.string.edit_undone_form
            EditStep.Picture -> R.string.edit_undone_picture
            EditStep.Room -> R.string.edit_undone_room
            EditStep.Section -> R.string.edit_undone_section
            EditStep.Bundle -> R.string.edit_undone_bundle
            EditStep.Menu -> R.string.edit_undone_menu
            EditStep.Reset -> R.string.edit_undone_reset
            EditStep.Changed -> R.string.edit_undone_changed
        }

package io.github.hazymorning.zuhause

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.zIndex
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.edit.LocalArranging
import io.github.hazymorning.zuhause.edit.LocalSectionPlace
import io.github.hazymorning.zuhause.edit.SectionDrag
import io.github.hazymorning.zuhause.edit.SectionPlace
import io.github.hazymorning.zuhause.edit.arrangedHeading
import io.github.hazymorning.zuhause.edit.foldedBy
import io.github.hazymorning.zuhause.edit.sectionGrip

/**
 * A section of a page, of Home, a room, Lights or what a search found, an item of a list that keeps [Spacing.section]
 * between its items: its [heading], where it shows one, then what it holds ([content]). The gap between the two is the
 * column's, not either one's, so it is there only where both are: a section without a heading starts with what it
 * holds, a section's gap under the one before, as every section does. In edit mode ([isEditing]) the heading wears a
 * grip by which the section is moved ([drag], by its [key]), and a tap on it changes the section ([onChange]); what the
 * section holds folds away under it while a section is held. It slides to its place as the page's sections come or go,
 * or edit mode comes or goes ([LocalArranging]), and as they make room for the one held ([SectionDrag.isReordering]);
 * else it lies where the ones above it are laid out, frame by frame, as each of them grows or shrinks by its own
 * motion, so that nothing is moved twice. A section that comes fades in once it has room, one that goes fades out
 * before the others close up. What it holds knows where it lies ([LocalSectionPlace]), to keep it in sight as it folds
 * back.
 */
@Composable
internal fun <K : Any> LazyItemScope.PageSection(
    key: K,
    heading: SectionHeading?,
    drag: SectionDrag<K>,
    isEditing: Boolean,
    onChange: () -> Unit,
    content: @Composable () -> Unit,
) {
    val isLifted = drag.isLifted(key)
    val isArranging = LocalArranging.current
    // Whether the section came as the page was arranged: it fades in whole, its heading with it.
    val isComing = remember { isArranging }
    val place = remember { SectionPlace() }
    Column(
        modifier =
        Modifier
            .animateItem(
                fadeInSpec = Motion.fadeAfterMove(),
                placementSpec = Motion.slide.takeIf { (isArranging || drag.isReordering) && !isLifted },
                fadeOutSpec = Motion.fadeBeforeMove(),
            ).zIndex(if (isLifted) 1f else 0f)
            .onPlaced { place.coordinates = it },
        verticalArrangement = Arrangement.spacedBy(Spacing.heading),
    ) {
        if (heading != null) {
            // A heading that comes to a section as the page is arranged, as edit mode gives the rooms and the forecast
            // theirs, fades in once the section has made room for it.
            val appear = remember { Animatable(if (isArranging && !isComing) 0f else 1f) }
            LaunchedEffect(appear) { appear.animateTo(1f, Motion.fadeAfterMove()) }
            val next = heading.next.takeIf { !isEditing }
            SectionHeader(
                title = heading.title,
                next = next?.description,
                onNext = next?.onNext ?: {},
                modifier =
                Modifier
                    .graphicsLayer { alpha = appear.value }
                    .padding(horizontal = Spacing.page)
                    .then(heading.tag?.let { Modifier.testTag(it) } ?: Modifier)
                    .arrangedHeading(drag = drag, key = key, isEditing = isEditing, onTap = onChange),
                isRenamable = isEditing && heading.isRenamable,
                end = sectionGrip(isEditing = isEditing),
            )
        }
        Box(Modifier.foldedBy(drag)) {
            CompositionLocalProvider(LocalSectionPlace provides place) { content() }
        }
    }
}

/**
 * A section's heading: its [title], the page it leads on to outside edit mode ([next]), if it leads anywhere, and the
 * [tag] the emulator scenarios find it by. Where what a tap on it opens in edit mode renames the section
 * ([isRenamable]), it wears a pencil after its words there.
 */
internal class SectionHeading(
    val title: String,
    val next: HeadingNext? = null,
    val tag: String? = null,
    val isRenamable: Boolean = false,
)

/** Where a heading's chevron leads: what TalkBack says it opens ([description]) and how it gets there ([onNext]). */
internal class HeadingNext(val description: String, val onNext: () -> Unit)

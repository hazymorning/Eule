package io.github.hazymorning.zuhause

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.edit.LocalSectionPlace
import io.github.hazymorning.zuhause.edit.SectionDrag
import io.github.hazymorning.zuhause.edit.SectionPlace
import io.github.hazymorning.zuhause.edit.arrangedHeading
import io.github.hazymorning.zuhause.edit.foldedBy
import io.github.hazymorning.zuhause.edit.sectionGrip

/**
 * A section of Home or of a room, an item of a list that keeps [Spacing.section] between its items: its [heading],
 * where it shows one, then what it holds ([content]). The gap between the two is the column's, not either one's, so it
 * is there only where both are: a section without a heading starts with what it holds, a section's gap under the one
 * before, as every section does. In edit mode ([isEditing]) the heading wears a grip by which the section is
 * moved ([drag], by its [key]), and a tap on it changes the section ([onChange]); what the section holds folds away
 * under it while a section is held. The section fades in and out, and slides to its place as the sections change. What
 * it holds knows where it lies ([LocalSectionPlace]), to keep it in sight as it folds back.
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
    val place = remember { SectionPlace() }
    Column(
        modifier =
        Modifier
            .animateItem(
                fadeInSpec = Motion.fade(),
                placementSpec = Motion.reorder<IntOffset>().takeIf { !isLifted },
                fadeOutSpec = Motion.fade(),
            ).zIndex(if (isLifted) 1f else 0f)
            .onPlaced { place.coordinates = it },
        verticalArrangement = Arrangement.spacedBy(Spacing.heading),
    ) {
        if (heading != null) {
            val action = heading.action.takeIf { !isEditing }
            SectionHeader(
                title = heading.title,
                action = action?.text,
                onAction = action?.onAction ?: {},
                isActionMuted = action?.isMuted == true,
                modifier =
                Modifier
                    .padding(horizontal = Spacing.page)
                    .then(heading.tag?.let { Modifier.testTag(it) } ?: Modifier)
                    .arrangedHeading(drag = drag, key = key, isEditing = isEditing, onTap = onChange),
                end = sectionGrip(isEditing = isEditing),
            )
        }
        Box(Modifier.foldedBy(drag)) {
            CompositionLocalProvider(LocalSectionPlace provides place) { content() }
        }
    }
}

/**
 * A section's heading: its [title], the [action] at its end outside edit mode, if it offers one, and the [tag] the
 * emulator scenarios find it by.
 */
internal class SectionHeading(val title: String, val action: HeadingAction? = null, val tag: String? = null)

/** A heading's action: its words, whether it leads to another view rather than acting ([isMuted]), and what it does. */
internal class HeadingAction(val text: String, val isMuted: Boolean, val onAction: () -> Unit)

package io.github.hazymorning.zuhause.design.component

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.Spacing

/**
 * The top of Home (screens 1.1): the greeting, or in its slot the connection notice, else the
 * update notice for [updateVersion]; then the status line. Whatever takes the slot cross-fades with
 * what was there. The header starts `Spacing.s3` under the status bar.
 */
@Composable
public fun HomeHeader(
    timeOfDay: TimeOfDay,
    statusParts: List<StatusPart>,
    onOpenStatus: (List<StatusPart>) -> Unit,
    onEdit: (() -> Unit)?,
    modifier: Modifier = Modifier,
    connection: ConnectionNotice? = null,
    updateVersion: String? = null,
    onOpenUpdate: () -> Unit = {},
) {
    val slot: Any = connection ?: updateVersion?.let(::UpdateSlot) ?: timeOfDay
    Column(
        modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = Spacing.screenMargin, end = Spacing.screenMargin, top = Spacing.s3),
    ) {
        Crossfade(targetState = slot, animationSpec = Motion.fade(), label = "greeting") { shown ->
            when (shown) {
                is ConnectionNotice -> Notice(connection = shown)
                is UpdateSlot -> UpdateNotice(version = shown.version, onOpenUpdate = onOpenUpdate, onEdit = onEdit)
                else -> Greeting(timeOfDay = timeOfDay)
            }
        }
        Spacer(Modifier.height(Spacing.s1))
        StatusLine(parts = statusParts, onOpen = onOpenStatus, onEdit = onEdit)
    }
}

private data class UpdateSlot(val version: String)

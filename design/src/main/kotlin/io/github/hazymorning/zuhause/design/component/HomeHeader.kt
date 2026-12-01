package io.github.hazymorning.zuhause.design.component

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TestTags

/**
 * The top of Home (screens 1.1): the greeting, or in its slot the connection notice, else the
 * update notice for [updateVersion]; then the status line. Whatever takes the slot cross-fades with
 * what was there. The header starts `Spacing.s3` under the status bar. With [onOpenSettings], a
 * settings button ends the slot's row, as the way into Settings while edit mode is missing.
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
    onOpenSettings: (() -> Unit)? = null,
) {
    val slot: Any = connection ?: updateVersion?.let(::UpdateSlot) ?: timeOfDay
    Column(
        modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = Spacing.screenMargin, end = Spacing.screenMargin, top = Spacing.s3),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Crossfade(
                targetState = slot,
                modifier = Modifier.weight(1f),
                animationSpec = Motion.fade(),
                label = "greeting",
            ) { shown ->
                when (shown) {
                    is ConnectionNotice -> Notice(connection = shown)
                    is UpdateSlot -> UpdateNotice(version = shown.version, onOpenUpdate = onOpenUpdate, onEdit = onEdit)
                    else -> Greeting(timeOfDay = timeOfDay)
                }
            }
            onOpenSettings?.let { open ->
                IconButton(
                    icon = R.drawable.icon_settings,
                    description = stringResource(R.string.edit_settings),
                    onTap = open,
                    modifier = Modifier.testTag(TestTags.HOME_SETTINGS),
                )
            }
        }
        Spacer(Modifier.height(Spacing.s1))
        StatusLine(parts = statusParts, onOpen = onOpenStatus, onEdit = onEdit)
    }
}

private data class UpdateSlot(val version: String)

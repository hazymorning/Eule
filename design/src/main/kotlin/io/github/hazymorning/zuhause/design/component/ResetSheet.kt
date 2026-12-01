package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles

/**
 * Reset to automatic (components 7.17). For a [room], one row: its [changes] (the number of stored
 * changes) and the [parts] they touch ("order", "names"). For Home ([room] null), the Home row with
 * [changes] and Everything with [everythingChanges] over Home and [everythingRooms] rooms, its
 * summary naming only the places that have changes. A reset applies at once,
 * closes the sheet and offers Undo; Home Assistant is never touched.
 */
@Composable
public fun ResetSheet(
    changes: Int,
    parts: List<String>,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
    room: String? = null,
    everythingChanges: Int = 0,
    everythingRooms: Int = 0,
    onResetEverything: () -> Unit = {},
) {
    val palette = AppTheme.palette
    Column(modifier.fillMaxWidth()) {
        SheetHead(
            icon = R.drawable.icon_reset,
            name = stringResource(R.string.edit_reset_heading),
            subLine = stringResource(R.string.edit_reset_sub),
            isSubLineName = false,
        )
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
            ResetRow(
                name = room ?: stringResource(R.string.edit_home),
                summary = summary(changes = changes, parts = parts),
                isEnabled = changes > 0,
                onReset = onReset,
            )
            if (room == null) {
                val everything =
                    everythingSummary(homeChanges = changes, changes = everythingChanges, rooms = everythingRooms)
                ResetRow(
                    name = stringResource(R.string.edit_reset_everything),
                    summary = everything,
                    isEnabled = everythingChanges > 0,
                    onReset = onResetEverything,
                )
            }
        }
        AppText(
            text = stringResource(R.string.edit_reset_note),
            style = TextStyles.support,
            colour = palette.onSurfaceMuted,
            modifier = Modifier.padding(top = Spacing.s3),
            maxLines = 2,
        )
    }
}

@Composable
private fun summary(changes: Int, parts: List<String>): String =
    when {
        changes == 0 -> stringResource(R.string.edit_no_changes)
        parts.isEmpty() -> changeCount(changes)
        else -> stringResource(R.string.edit_reset_summary, changeCount(changes), parts.joinToString(PART_SEPARATOR))
    }

// Names only the places with changes: Home, the rooms, or both.
@Composable
private fun everythingSummary(homeChanges: Int, changes: Int, rooms: Int): String {
    val count = changeCount(changes)
    val roomCount = pluralStringResource(id = R.plurals.edit_reset_count_rooms, count = rooms, rooms)
    return when {
        changes == 0 -> stringResource(R.string.edit_no_changes)
        rooms == 0 -> stringResource(R.string.edit_reset_everything_summary_home, count)
        homeChanges == 0 -> stringResource(R.string.edit_reset_everything_summary_rooms, count, roomCount)
        else -> stringResource(R.string.edit_reset_everything_summary, count, roomCount)
    }
}

@Composable
private fun changeCount(changes: Int): String =
    pluralStringResource(id = R.plurals.edit_reset_count_changes, count = changes, changes)

private const val PART_SEPARATOR = ", "

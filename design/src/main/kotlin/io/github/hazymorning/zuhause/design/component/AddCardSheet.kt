package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles

/**
 * Add card (components 7.21), the content of a [FullHeightSheet]: a search over every control, to
 * [room] (null: the favourites). [results] are the matches in their order; while [query] is empty
 * they are every control, by room, and each room gets a heading. [total] counts every control. Add
 * places a card and the sheet stays open; [onClose] closes it.
 */
@Composable
public fun ColumnScope.AddCardSheet(
    query: TextFieldState,
    results: List<AddCardResult>,
    total: Int,
    onAdd: (AddCardResult) -> Unit,
    onClose: () -> Unit,
    room: String? = null,
) {
    val palette = AppTheme.palette
    val target =
        if (room == null) {
            stringResource(
                R.string.edit_add_card_to_favourites,
            )
        } else {
            stringResource(R.string.edit_add_card_to, room)
        }
    FullHeightHead(title = stringResource(R.string.edit_add_card), subLine = target, onClose = onClose)
    SearchField(state = query, placeholder = stringResource(R.string.edit_add_card_search), isFocusedFirst = true)
    val isSearching = query.text.isNotBlank()
    val count =
        if (isSearching) {
            pluralStringResource(id = R.plurals.edit_add_card_count_of, count = total, results.size, total)
        } else {
            pluralStringResource(id = R.plurals.edit_add_card_count, count = total, total)
        }
    AppText(
        text = count,
        style = TextStyles.support,
        colour = palette.onSurfaceMuted,
        modifier = Modifier.padding(top = Spacing.s3, bottom = Spacing.s1),
        maxLines = 1,
    )
    if (isSearching && results.isEmpty()) {
        NoMatch(query = query.text.toString())
    } else {
        LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
            itemsIndexed(results, key = { _, result -> result.key }) { index, result ->
                val startsRoom = !isSearching && (index == 0 || results[index - 1].room != result.room)
                if (startsRoom) SectionHeading(text = result.room, isName = true)
                ResultRow(
                    icon = result.icon,
                    name = result.name,
                    lead = result.lead,
                    value = result.value,
                    isAdded = result.isAdded,
                    onAdd = { onAdd(result) },
                    hasDivider = index > 0 && !startsRoom,
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.NoMatch(query: String) {
    val palette = AppTheme.palette
    Column(
        Modifier
            .align(Alignment.CenterHorizontally)
            .widthIn(max = Sizes.proseMaxWidth)
            .padding(top = Spacing.s16),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppText(
            text = stringResource(R.string.edit_add_card_no_match, query),
            style = TextStyles.headingS.copy(textAlign = TextAlign.Center),
            colour = palette.onSurface,
            maxLines = 3,
        )
        AppText(
            text = stringResource(R.string.edit_add_card_no_match_body),
            style = TextStyles.body.copy(textAlign = TextAlign.Center),
            colour = palette.onSurfaceMuted,
            maxLines = 3,
        )
    }
}

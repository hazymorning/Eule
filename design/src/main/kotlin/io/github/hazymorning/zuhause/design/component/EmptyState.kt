package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles

/**
 * Home when Home Assistant has nothing this app shows (screens 11.3): centred, the rooms mark,
 * "Nothing to show yet", one line of why, and "Add card", which opens edit mode with Add card; no
 * button while [onAddCard] is null.
 */
@Composable
public fun HomeEmpty(onAddCard: (() -> Unit)?, modifier: Modifier = Modifier) {
    EmptyState(
        heading = stringResource(R.string.home_empty_heading),
        body = stringResource(R.string.home_empty_body),
        onAddCard = onAddCard,
        modifier = modifier,
    )
}

/**
 * A room with no visible card (screens 3.4): centred under its header, the rooms mark, "No cards
 * yet", one line of what belongs here, and "Add card", which opens edit mode with Add card for it;
 * no button while [onAddCard] is null.
 */
@Composable
public fun RoomEmpty(onAddCard: (() -> Unit)?, modifier: Modifier = Modifier) {
    EmptyState(
        heading = stringResource(R.string.room_empty_heading),
        body = stringResource(R.string.room_empty_body),
        onAddCard = onAddCard,
        modifier = modifier,
    )
}

@Composable
private fun EmptyState(heading: String, body: String, onAddCard: (() -> Unit)?, modifier: Modifier = Modifier) {
    val palette = AppTheme.palette
    Column(
        modifier.fillMaxWidth().padding(horizontal = Spacing.screenMargin),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            icon = R.drawable.icon_rooms,
            size = scaledIconSize(IconSizes.empty),
            colour = palette.onSurfaceMuted,
            description = null,
        )
        Spacer(Modifier.height(Spacing.s3))
        AppText(
            text = heading,
            style = TextStyles.headingS.merge(textAlign = TextAlign.Center),
            colour = palette.onSurface,
        )
        Spacer(Modifier.height(Spacing.s2))
        AppText(
            text = body,
            style = TextStyles.body.merge(textAlign = TextAlign.Center),
            colour = palette.onSurfaceMuted,
            modifier = Modifier.widthIn(max = Sizes.proseMaxWidth),
        )
        if (onAddCard != null) {
            Spacer(Modifier.height(Spacing.s5))
            MainButton(
                text = stringResource(R.string.edit_add_card),
                onTap = onAddCard,
                icon = R.drawable.icon_add,
                isLarge = true,
            )
        }
    }
}

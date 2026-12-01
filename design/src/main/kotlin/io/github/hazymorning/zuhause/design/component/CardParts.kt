package io.github.hazymorning.zuhause.design.component

import android.view.View
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.Alphas
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Haptics
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.Strokes
import io.github.hazymorning.zuhause.design.TextStyles
import io.github.hazymorning.zuhause.design.TouchTargets

/**
 * A card's top row (components 3.2): [content] (the main icon or an image), then the aside value at the
 * end, ending `Spacing.s12` + `Spacing.s1` from the card's edge when [clearsCorner], so the details
 * handle's target stays free.
 */
@Composable
internal fun CardTopRow(
    size: CardSize,
    aside: String?,
    colours: CardColours,
    clearsCorner: Boolean,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.cardTopRow),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        content()
        Spacer(Modifier.weight(1f))
        if (aside != null) {
            val style = if (size == CardSize.Large) TextStyles.numeralL else TextStyles.numeralM
            AppText(text = aside, style = style, colour = { colours.name }, maxLines = 1)
            if (clearsCorner) Spacer(Modifier.width(cornerClearance(size)))
        }
    }
}

private fun cornerClearance(size: CardSize): Dp = Spacing.s12 + Spacing.s1 - cardPadding(size)

/** The details handle, or the warning mark in its place, at the card's top-right corner, inset `Spacing.s1`. */
@Composable
internal fun BoxScope.CardCorner(
    colours: CardColours,
    showsHandle: Boolean,
    showsWarningMark: Boolean,
    onOpenDetails: () -> Unit,
    onEdit: (() -> Unit)?,
) {
    val corner =
        Modifier
            .align(Alignment.TopEnd)
            .padding(top = Spacing.s1, end = Spacing.s1)
    if (showsWarningMark) {
        Box(corner.size(TouchTargets.min), contentAlignment = Alignment.Center) {
            WarningMark(size = scaledIconSize(IconSizes.card), colour = colours.warning)
        }
    } else if (showsHandle) {
        DetailsHandle(onTap = onOpenDetails, onEdit = onEdit, colour = { colours.onFill }, modifier = corner)
    }
}

/**
 * The main icon at its size, or the card's image in its place (components 3.4): a circle of
 * `Sizes.imageThumb` (`imageThumbLarge` on a large card), ringed in `hairline`, at
 * `Alphas.unavailableImage` on an unavailable card.
 */
@Composable
internal fun CardIcon(
    @DrawableRes icon: Int,
    image: ImageBitmap?,
    size: CardSize,
    colours: CardColours,
    isUnavailable: Boolean,
) {
    if (image == null) {
        Icon(icon = icon, size = mainIconSize(size), colour = colours.icon, description = null)
    } else {
        Image(
            bitmap = image,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = if (isUnavailable) Alphas.unavailableImage else 1f,
            modifier =
            Modifier
                .size(if (size == CardSize.Large) Sizes.imageThumbLarge else Sizes.imageThumb)
                .clip(CircleShape)
                .border(width = Strokes.imageRing, color = AppTheme.palette.hairline, shape = CircleShape),
        )
    }
}

/** Media art in place of the main icon: a rounded square of `Sizes.artSmall` or `Sizes.artLarge` (components 3.9). */
@Composable
internal fun CardArt(art: ImageBitmap, size: Dp, isUnavailable: Boolean) {
    val radius = if (size == Sizes.artLarge) Radii.artLarge else Radii.artSmall
    Image(
        bitmap = art,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        alpha = if (isUnavailable) Alphas.unavailableImage else 1f,
        modifier = Modifier.size(size).clip(RoundedCornerShape(radius)),
    )
}

@Composable
internal fun CardName(name: String, size: CardSize, colours: CardColours) {
    val style = if (size == CardSize.Large) TextStyles.headingS else TextStyles.strong
    AppText(text = name, style = style, colour = { colours.name }, maxLines = 2, nameLocale = AppTheme.nameLocale)
}

/**
 * A card's state line: the pending ring before it while pending; in an error `supportStrong` in the
 * warning role. A lead (a favourite's room on Home, an unavailable sensor's name) and the text are
 * laid out as lead and value, so the text stays whole (components 0.4).
 */
@Composable
internal fun CardStateLine(line: StateLine, colours: CardColours) {
    val style = if (line.isError) TextStyles.supportStrong else TextStyles.support
    val colour = if (line.isError) colours::warning else colours::stateLine
    if (line.text.isEmpty()) return
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (line.isPending) {
            PendingRing(colour = { colours.stateLine })
            Spacer(Modifier.width(Spacing.inlineGap))
        }
        if (line.lead == null && line.isName) {
            AppText(
                text = line.text,
                style = style,
                colour = { colour() },
                maxLines = 2,
                nameLocale = AppTheme.nameLocale,
            )
        } else if (line.lead == null) {
            AppText(text = line.text, style = style, colour = { colour() })
        } else {
            LeadAndValue(
                lead = line.lead,
                value = line.text,
                style = style,
                colour = { colour() },
                valueIsName = line.isName,
            )
        }
    }
}

/** "Switching on" or "Switching off", while a toggle is pending. */
@Composable
internal fun switchingText(isOn: Boolean): String =
    stringResource(if (isOn) R.string.card_switching_on else R.string.card_switching_off)

/** The custom action "Details" (`card_details_action`). */
@Composable
internal fun detailsAction(onOpenDetails: () -> Unit): CustomAccessibilityAction =
    CustomAccessibilityAction(stringResource(R.string.card_details_action)) {
        onOpenDetails()
        true
    }

/** Plays `Haptics.error` when a card turns to error, not when it appears in one. */
@Composable
internal fun ErrorHaptic(isError: Boolean) {
    val view: View = LocalView.current
    val previous = remember { mutableStateOf(isError) }
    LaunchedEffect(isError) {
        if (isError && !previous.value) Haptics.error.play(view)
        previous.value = isError
    }
}

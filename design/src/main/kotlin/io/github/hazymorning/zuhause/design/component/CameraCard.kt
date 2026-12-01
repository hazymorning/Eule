package io.github.hazymorning.zuhause.design.component

import android.text.format.DateFormat
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.FixedColours
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Scrims
import io.github.hazymorning.zuhause.design.TextStyles
import io.github.hazymorning.zuhause.design.drawTextScrim
import java.time.LocalTime

/**
 * The card of a camera (components 3.14): its [still] fills the card, and a tap opens its sheet.
 * [stillTime] is when the still was taken. [isRefreshing] shows that a still older than
 * `Timing.stillStale` is loading; [isError] that it did not load. A new still cross-fades over the
 * old.
 */
@Composable
public fun CameraCard(
    name: String,
    size: CardSize,
    still: ImageBitmap?,
    stillTime: LocalTime?,
    onOpenDetails: () -> Unit,
    onOpenUnavailable: () -> Unit,
    onEdit: (() -> Unit)?,
    modifier: Modifier = Modifier,
    room: String? = null,
    isRefreshing: Boolean = false,
    isError: Boolean = false,
    isUnavailable: Boolean = false,
    isDisabled: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
    isEditing: Boolean = false,
    isHidden: Boolean = false,
    isPickedUp: Boolean = false,
    onMoveEarlier: (() -> Unit)? = null,
    onMoveLater: (() -> Unit)? = null,
    onResize: ((CardSize) -> Unit)? = null,
    onHide: (() -> Unit)? = null,
    onShow: (() -> Unit)? = null,
    onPin: (() -> Unit)? = null,
    onUnpin: (() -> Unit)? = null,
) {
    val edit =
        CardEdit(
            name = name,
            isEditing = isEditing,
            isHidden = isHidden,
            isPickedUp = isPickedUp,
            size = size,
            sizes = CardSize.entries,
            onEdit = onEdit,
            onMoveEarlier = onMoveEarlier,
            onMoveLater = onMoveLater,
            onResize = onResize,
            onHide = onHide,
            onShow = onShow,
            onPin = onPin,
            onUnpin = onUnpin,
        )
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val message = rememberCardMessage()
    val condition =
        CardCondition(
            isUnavailable = isUnavailable,
            isDisabled = isDisabled,
            isError = isError,
            isPending = isRefreshing,
        )
    val drawn = drawnSize(size)
    val shownStill = still.takeUnless { condition.isUnavailable }
    val time =
        stillTime?.let { taken ->
            Formats.timeOfDay(
                time = taken,
                locale = LocalConfiguration.current.locales[0],
                is24Hour = DateFormat.is24HourFormat(LocalContext.current),
            )
        }
    val line = cameraLine(time = time, condition = condition)
    // On a still the text is white over its scrim; without one the card is an ordinary surface.
    val colours =
        rememberCardColours(
            fill = CardFill.Unlit,
            condition = condition.takeIf { shownStill == null } ?: CardCondition(),
        )
    val textColours = shownStill?.let { imageTextColours(isError = condition.isError) }
    val scrim = remember { TextScrimAnchor() }
    CardBody(
        size = drawn,
        colours = colours,
        condition = CardCondition(isUnavailable = condition.isUnavailable),
        interactionSource = source,
        semantics =
        cardSemantics(
            name = name,
            room = room,
            state =
            message.text ?: time?.takeIf { line.isPlain }?.let { taken ->
                stringResource(
                    R.string.card_camera_description,
                    taken,
                )
            } ?: line.text,
            role = Role.Button,
            condition = CardCondition(isUnavailable = condition.isUnavailable, isDisabled = condition.isDisabled),
            isAnnounced = message.text != null,
        ),
        edit = edit,
        modifier =
        modifier.tapInput(
            condition = condition,
            message = message,
            onOpenUnavailable = onOpenUnavailable,
            onEdit = onEdit,
            edit = edit,
            interactionSource = source,
            operation = onOpenDetails,
        ),
    ) {
        Crossfade(
            targetState = shownStill,
            animationSpec = Motion.backdropCrossfade(),
            modifier = Modifier.matchParentSize().scrimImage(scrim),
            label = "still",
        ) { image ->
            if (image != null) {
                Image(
                    bitmap = image,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier =
                    Modifier.fillMaxSize().drawWithContent {
                        drawContent()
                        drawTextScrim(scrim = Scrims.cameraStill, textTop = scrim.textTop)
                    },
                )
            }
        }
        CardColumn(
            size = drawn,
            top = {
                if (shownStill == null) {
                    CardIcon(
                        icon = R.drawable.icon_camera,
                        image = null,
                        size = drawn,
                        colours = colours,
                        isUnavailable = condition.isUnavailable,
                    )
                } else {
                    // Holds the text block at the bottom of the card, as it is with the icon.
                    Spacer(Modifier)
                }
            },
        ) {
            if (textColours == null) {
                CardName(name = name, size = drawn, colours = colours)
                CardStateLine(
                    line = line.shown(message = message, room = room),
                    colours = colours,
                )
            } else {
                Column(Modifier.scrimText(scrim)) {
                    AppText(text = name, style = TextStyles.strong, colour = FixedColours.onImage, maxLines = 2)
                    CardStateLine(
                        line = line.shown(message = message, room = room),
                        colours = textColours,
                    )
                }
            }
        }
    }
}

@Composable
private fun cameraLine(time: String?, condition: CardCondition): StateLine =
    when {
        condition.isUnavailable -> StateLine(text = stringResource(R.string.card_unavailable))
        condition.isError -> StateLine(text = stringResource(R.string.card_camera_not_loaded), isError = true)
        condition.isPending -> StateLine(text = stringResource(R.string.card_camera_refreshing), isPending = true)
        time != null -> StateLine(text = stringResource(R.string.card_camera_still, time))
        else -> StateLine(text = stringResource(R.string.card_unknown))
    }

// Over a still, the state line and its ring are onImageMuted, an error included.
@Composable
private fun imageTextColours(isError: Boolean): CardColours {
    val muted = FixedColours.onImageMuted
    val roles =
        CardColours.Roles(
            fill = Color.Transparent,
            pressedFill = Color.Transparent,
            name = FixedColours.onImage,
            stateLine = muted,
            icon = FixedColours.onImage,
            warning = if (isError) muted else AppTheme.palette.warning,
            onFill = FixedColours.onImage,
            amount = Color.Transparent,
            // Over a still no role holds but the image's own text colour.
            hiddenOutline = FixedColours.onImage,
        )
    return remember(roles) { CardColours(roles) }
}

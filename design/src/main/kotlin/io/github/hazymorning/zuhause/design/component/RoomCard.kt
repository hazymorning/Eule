package io.github.hazymorning.zuhause.design.component

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.FixedColours
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles
import io.github.hazymorning.zuhause.design.palette.Backdrop

/**
 * A room's large card on Home (components 4.1), in the room's own palette: its face (the generated
 * ramp, or [backdrop]'s image, sharp), its name, the meta line with the [temperature] and the lights
 * that are on, and the room-light disc when the room has a [light]. A tap opens the room and a long
 * press opens edit mode; in edit mode a tap opens the room's edit sheet through [onOpen]. Its width
 * is the room row's; its height grows with the font scale. [isLightPending] and [isLightError] are
 * the room light's; while [isDisabled] the disc sends nothing and the room still opens. In edit mode
 * TalkBack offers [onMoveEarlier] and [onMoveLater]. [onTextTop] gets the top of the name and meta
 * (px from the card's top), where `Scrims.roomCardImage` reaches its flat alpha, for the room
 * transition's settling picture.
 */
@Suppress("LongParameterList") // A room card takes the states of components 4.1 one by one.
@Composable
public fun RoomCard(
    name: String,
    backdrop: Backdrop,
    temperature: Double?,
    light: RoomLight?,
    onOpen: () -> Unit,
    onToggleLight: () -> Unit,
    onEdit: (() -> Unit)?,
    modifier: Modifier = Modifier,
    isLightPending: Boolean = false,
    isLightError: Boolean = false,
    isDisabled: Boolean = false,
    isEditing: Boolean = false,
    isHidden: Boolean = false,
    onMoveEarlier: (() -> Unit)? = null,
    onMoveLater: (() -> Unit)? = null,
    onTextTop: (Float) -> Unit = {},
    interactionSource: MutableInteractionSource? = null,
) {
    AppTheme(backdrop = backdrop) {
        RoomCardContent(
            name = name,
            backdrop = backdrop,
            temperature = temperature,
            light = light,
            condition =
            roomLightCondition(
                light = light,
                isPending = isLightPending,
                isError = isLightError,
                isDisabled = isDisabled,
            ),
            message = rememberCardMessage(),
            onOpen = onOpen,
            onToggleLight = onToggleLight,
            onEdit = onEdit,
            modifier = modifier,
            isEditing = isEditing,
            isHidden = isHidden,
            moves = RoomMoves(onMoveEarlier = onMoveEarlier, onMoveLater = onMoveLater),
            onTextTop = onTextTop,
            interactionSource = interactionSource ?: remember { MutableInteractionSource() },
        )
    }
}

/** A room card in its room's palette, with the room light's [condition] and the [message] its meta line shows. */
@Suppress("LongParameterList") // As RoomCard.
@Composable
internal fun RoomCardContent(
    name: String,
    backdrop: Backdrop,
    temperature: Double?,
    light: RoomLight?,
    condition: CardCondition,
    message: CardMessage,
    onOpen: () -> Unit,
    onToggleLight: () -> Unit,
    onEdit: (() -> Unit)?,
    modifier: Modifier = Modifier,
    isEditing: Boolean = false,
    isHidden: Boolean = false,
    moves: RoomMoves = RoomMoves(),
    onTextTop: (Float) -> Unit = {},
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    discInteractionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val meta = roomMeta(temperature = temperature, light = light, isError = condition.isError, message = message.text)
    val scrim = rememberTextScrimAnchor(onTextTop)
    val isOnImage = backdrop.isImage
    val isOneColumn = TextStyles.fontScale >= TextStyles.scaleOneColumn
    RoomSurface(
        backdrop = backdrop,
        radius = Radii.roomCard,
        description = roomDescription(name = name, temperature = temperature, light = light),
        isEditing = isEditing,
        isHidden = isHidden,
        isWarning = meta.isWarning,
        catchSideways = false,
        onOpen = onOpen,
        onEdit = onEdit,
        interactionSource = interactionSource,
        scrim = scrim,
        moves = moves,
        modifier = modifier.fillMaxWidth().height(roomCardHeight()),
    ) {
        val disc =
            @Composable { discModifier: Modifier ->
                if (light != null) {
                    RoomLightDisc(
                        light = light,
                        room = name,
                        isOnImage = isOnImage,
                        condition = condition,
                        isEditing = isEditing,
                        message = message,
                        onToggle = onToggleLight,
                        onOpenRoom = onOpen,
                        onEdit = onEdit,
                        interactionSource = discInteractionSource,
                        modifier = discModifier,
                    )
                }
            }
        val padding = Modifier.padding(start = Spacing.s6, top = Spacing.s5, end = Spacing.s5, bottom = Spacing.s5)
        if (isOneColumn) {
            // From scaleOneColumn the disc sits at the top end and the text takes the full inner width.
            Box(Modifier.fillMaxSize().then(padding)) {
                disc(Modifier.align(Alignment.TopEnd))
                RoomCardText(
                    name = name,
                    meta = meta,
                    isOnImage = isOnImage,
                    modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().scrimText(scrim),
                )
            }
        } else {
            Row(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .then(padding),
                verticalAlignment = Alignment.Bottom,
            ) {
                RoomCardText(
                    name = name,
                    meta = meta,
                    isOnImage = isOnImage,
                    modifier = Modifier.weight(1f).scrimText(scrim),
                )
                if (light != null) Spacer(Modifier.width(Spacing.s3))
                disc(Modifier)
            }
        }
    }
}

// The name over the meta: the card's text block, which the image scrim is anchored to.
@Composable
private fun RoomCardText(name: String, meta: RoomMeta, isOnImage: Boolean, modifier: Modifier = Modifier) {
    Column(modifier.clearAndSetSemantics {}) {
        AppText(
            text = name,
            style = TextStyles.headingS,
            colour = if (isOnImage) FixedColours.onImage else AppTheme.palette.onSurface,
            maxLines = 2,
        )
        RoomCardForeground(meta = meta, isOnImage = isOnImage)
    }
}

/**
 * What a room card shows over its face besides the name and the disc (glossary: Room card): its
 * meta, "21.3° · 1 light on" as a lead and value (two lines where both do not fit one). It says
 * "Lights didn't respond" in a warning role while the room light is in error, and "Not connected"
 * after a tap while disabled. The room transition draws a copy of it at the card's place.
 */
@Composable
public fun RoomCardForeground(
    temperature: Double?,
    light: RoomLight?,
    isOnImage: Boolean,
    modifier: Modifier = Modifier,
    isLightError: Boolean = false,
) {
    RoomCardForeground(
        meta = roomMeta(temperature = temperature, light = light, isError = isLightError, message = null),
        isOnImage = isOnImage,
        modifier = modifier,
    )
}

@Composable
private fun RoomCardForeground(meta: RoomMeta, isOnImage: Boolean, modifier: Modifier = Modifier) {
    val palette = AppTheme.palette
    Crossfade(targetState = meta, modifier = modifier, animationSpec = Motion.fade(), label = "meta") { shown ->
        val colour =
            when {
                shown.isWarning && isOnImage -> palette.warningOnImage
                shown.isWarning -> palette.warning
                isOnImage -> FixedColours.onImageMuted
                else -> palette.onSurfaceMuted
            }
        if (shown.lead != null || shown.value != null) {
            LeadAndValue(lead = shown.lead, value = shown.value, style = TextStyles.body, colour = { colour })
        }
    }
}

/**
 * A room's meta as a lead and value (components 0.4): the temperature and the lights, or a message
 * alone as the value, so it is never cut; and whether it warns.
 */
@Immutable
internal data class RoomMeta(val lead: String?, val value: String?, val isWarning: Boolean = false)

/**
 * The meta line: a short [message] while it lasts, the error while the room light has one, else the
 * room temperature and the lights, each only when known.
 */
@Composable
internal fun roomMeta(temperature: Double?, light: RoomLight?, isError: Boolean, message: String?): RoomMeta {
    val locale = LocalConfiguration.current.locales[0]
    return when {
        message != null -> {
            RoomMeta(lead = null, value = message)
        }

        isError -> {
            RoomMeta(lead = null, value = stringResource(R.string.room_lights_error), isWarning = true)
        }

        else -> {
            RoomMeta(
                lead = temperature?.let { Formats.measuredTemperature(value = it, locale = locale) },
                value = light?.let { roomLightsText(it) },
            )
        }
    }
}

/** "Living Room, 21.3 degrees, 1 light on. Opens the room.", or "More. Opens the room." */
@Composable
internal fun roomDescription(name: String, temperature: Double?, light: RoomLight?): String {
    val locale = LocalConfiguration.current.locales[0]
    val spoken =
        listOfNotNull(
            temperature?.let { value ->
                stringResource(
                    R.string.card_degrees_description,
                    Formats.measuredTemperature(value = value, locale = locale).removeSuffix(DEGREE),
                )
            },
            light?.let { roomLightsText(it) },
        )
    return if (spoken.isEmpty()) {
        stringResource(R.string.room_card_description_name_only, name)
    } else {
        stringResource(R.string.room_card_description, name, spoken.joinToString())
    }
}

/** The room light's states by their precedence: unavailable, disabled, error, pending. */
internal fun roomLightCondition(
    light: RoomLight?,
    isPending: Boolean,
    isError: Boolean,
    isDisabled: Boolean,
): CardCondition =
    CardCondition(
        isUnavailable = light?.isUnavailable == true,
        isDisabled = isDisabled,
        isError = isError,
        isPending = isPending,
    )

/** Every room card in the row has this height: `Sizes.roomCardHeight`, growing with 0.8 of the font scale. */
@Composable
@ReadOnlyComposable
internal fun roomCardHeight(): Dp = Sizes.roomCardHeight * maxOf(a = 1f, b = ROOM_CARD_GROWTH * TextStyles.fontScale)

private const val ROOM_CARD_GROWTH = 0.8f
private const val DEGREE = "°"

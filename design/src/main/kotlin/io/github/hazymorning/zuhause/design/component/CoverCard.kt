package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import io.github.hazymorning.zuhause.design.Alphas
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.Haptics
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Strokes
import io.github.hazymorning.zuhause.design.Timing

/**
 * The card of a blind, shade, curtain, garage door or gate (components 3.8). [position] is how far
 * it is open, 0 to 100, when known; else [isOpen] says whether it is. [isOpening] and [isClosing]
 * say it moves (reported, or expected while pending; pending with neither is a stop). A tap opens a
 * closed cover, closes an open one and stops a moving one. A garage door or gate
 * ([isHoldSurface]) opens and closes only by hold, like a lock, and a tap stops it while it moves.
 */
@Composable
public fun CoverCard(
    name: String,
    @DrawableRes icon: Int,
    size: CardSize,
    position: Int?,
    isOpen: Boolean?,
    isOpening: Boolean,
    isClosing: Boolean,
    isHoldSurface: Boolean,
    onOpen: () -> Unit,
    onClose: () -> Unit,
    onStop: () -> Unit,
    onOpenDetails: () -> Unit,
    onOpenHoldConfirm: () -> Unit,
    onOpenUnavailable: () -> Unit,
    onEdit: (() -> Unit)?,
    modifier: Modifier = Modifier,
    room: String? = null,
    image: ImageBitmap? = null,
    isPending: Boolean = false,
    isError: Boolean = false,
    isUnavailable: Boolean = false,
    isDisabled: Boolean = false,
    holdState: HoldState = rememberHoldState(),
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
            sizes = smallAndWide,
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
            isPending = isPending,
        )
    val isMoving = isOpening || isClosing
    val isLit = position?.let { it > 0 } ?: (isOpen == true)
    val line =
        coverLine(
            position = position,
            isOpen = isOpen,
            isOpening = isOpening,
            isClosing = isClosing,
            condition = condition,
        )
    // Reported movement shows as pending, with the ring.
    val shown =
        CardCondition(
            isUnavailable = condition.isUnavailable,
            isDisabled = condition.isDisabled,
            isError = condition.isError,
            isPending = line.isPending,
        )
    val colours = rememberCardColours(fill = if (isLit) CardFill.Lit else CardFill.Unlit, condition = shown)
    val band by animateFloatAsState(
        targetValue = (FULL - (position ?: FULL)) / FULL.toFloat(),
        animationSpec = Motion.stateChange(),
        label = "band",
    )
    val coverBand = AppTheme.palette.coverBand
    val currentLit by rememberUpdatedState(isLit)
    val send = coverCommand(isMoving = isMoving, isLit = isLit, onOpen = onOpen, onClose = onClose, onStop = onStop)
    // A hold's command is fixed at touch-down; nothing is sent if the cover got there meanwhile.
    val command = { if (currentLit == isLit) send() }
    val trackColours = holdTrackColours(isLit = isLit)
    ErrorHaptic(condition.isError)
    ControlCard(
        name = name,
        icon = icon,
        size = drawnSize(size.atMost(CardSize.Wide)),
        colours = colours,
        condition = shown,
        line = line.shown(message = message, room = room, isHolding = holdState.isHolding),
        interactionSource = source,
        semantics =
        coverSemantics(
            name = name,
            room = room,
            state = line.shown(message = message, room = null, isHolding = holdState.isHolding).text,
            isHoldSurface = isHoldSurface,
            isLit = isLit,
            condition = condition,
            actions =
            coverActions(
                onOpen = onOpen,
                onClose = onClose,
                onStop = onStop,
                onOpenDetails = onOpenDetails.takeIf { position != null },
            ),
            onOpenHoldConfirm = onOpenHoldConfirm,
            onEdit = onEdit,
        ),
        onEdit = onEdit,
        edit = edit,
        modifier =
        modifier.coverInput(
            isHoldSurface = isHoldSurface,
            holdState = holdState,
            condition = condition,
            isMoving = isMoving,
            isLit = isLit,
            message = message,
            command = command,
            onOpenUnavailable = onOpenUnavailable,
            onEdit = onEdit,
            edit = edit,
            interactionSource = source,
        ),
        image = image,
        onOpenDetails = onOpenDetails.takeIf { position != null && !isHoldSurface },
        drawAmount = {
            if (isLit && position != null && !condition.isUnavailable) {
                drawCoverBand(closed = band, band = coverBand, edge = colours.onFill.copy(alpha = Alphas.coverEdge))
            }
        },
        drawOver = { if (isHoldSurface) drawHoldTrack(state = holdState, colours = trackColours) },
    )
}

// Stop while it moves, else close an open cover or open a closed one.
private fun coverCommand(
    isMoving: Boolean,
    isLit: Boolean,
    onOpen: () -> Unit,
    onClose: () -> Unit,
    onStop: () -> Unit,
): () -> Unit =
    when {
        isMoving -> onStop
        isLit -> onClose
        else -> onOpen
    }

// A tap sends the command at once, but on a garage door or gate only a stop; else it explains the hold.
@Suppress("LongParameterList") // It passes on Modifier.hold or Modifier.cardInput, as the cover needs.
private fun Modifier.coverInput(
    isHoldSurface: Boolean,
    holdState: HoldState,
    condition: CardCondition,
    isMoving: Boolean,
    isLit: Boolean,
    message: CardMessage,
    command: () -> Unit,
    onOpenUnavailable: () -> Unit,
    onEdit: (() -> Unit)?,
    edit: CardEdit,
    interactionSource: MutableInteractionSource,
): Modifier =
    composed {
        val view = LocalView.current
        val holdText = stringResource(if (isLit) R.string.card_hold_close else R.string.card_hold_open)
        if (isHoldSurface) {
            holdInput(
                state = holdState,
                isHoldable = condition.isOperable && !condition.isPending && !isMoving,
                margin = Timing.unlockHoldMargin,
                onExplain = {
                    message.operate(condition = condition, view = view, onOpenUnavailable = onOpenUnavailable) {
                        if (isMoving) {
                            Haptics.run.play(view)
                            command()
                        } else if (!condition.isPending) {
                            message.show(holdText)
                        }
                    }
                },
                onComplete = command,
                edit = edit,
                interactionSource = interactionSource,
            )
        } else {
            tapInput(
                condition = condition,
                message = message,
                onOpenUnavailable = onOpenUnavailable,
                onEdit = onEdit,
                edit = edit,
                interactionSource = interactionSource,
            ) {
                Haptics.run.play(view)
                command()
            }
        }
    }

@Composable
private fun coverSemantics(
    name: String,
    room: String?,
    state: String,
    isHoldSurface: Boolean,
    isLit: Boolean,
    condition: CardCondition,
    actions: List<CustomAccessibilityAction>,
    onOpenHoldConfirm: () -> Unit,
    onEdit: (() -> Unit)?,
): SemanticsPropertyReceiver.() -> Unit =
    if (isHoldSurface) {
        holdSurfaceSemantics(
            name = name,
            room = room,
            state = state,
            holdLabel = stringResource(if (isLit) R.string.card_close_action else R.string.card_open_action),
            onOpenHoldConfirm = onOpenHoldConfirm,
            onEdit = onEdit,
            condition = condition,
        )
    } else {
        cardSemantics(
            name = name,
            room = room,
            state = state,
            role = Role.Button,
            condition = condition,
            isAnnounced = true,
            actions = actions,
        )
    }

@Composable
private fun coverLine(
    position: Int?,
    isOpen: Boolean?,
    isOpening: Boolean,
    isClosing: Boolean,
    condition: CardCondition,
): StateLine =
    when {
        condition.isUnavailable -> StateLine(text = stringResource(R.string.card_unavailable))
        condition.isError -> StateLine(text = stringResource(R.string.card_error), isError = true)
        isOpening -> StateLine(text = stringResource(R.string.card_cover_opening), isPending = true)
        isClosing -> StateLine(text = stringResource(R.string.card_cover_closing), isPending = true)
        condition.isPending -> StateLine(text = stringResource(R.string.card_cover_stopping), isPending = true)
        else -> StateLine(text = coverPositionText(position = position ?: isOpen?.let { if (it) FULL else 0 }))
    }

@Composable
private fun coverPositionText(position: Int?): String =
    when (position) {
        null -> {
            stringResource(R.string.card_unknown)
        }

        FULL -> {
            stringResource(R.string.card_cover_open)
        }

        0 -> {
            stringResource(R.string.card_cover_closed)
        }

        else -> {
            val percent = Formats.percentage(value = position, locale = LocalConfiguration.current.locales[0])
            stringResource(R.string.card_cover_percent_open, percent)
        }
    }

@Composable
private fun coverActions(
    onOpen: () -> Unit,
    onClose: () -> Unit,
    onStop: () -> Unit,
    onOpenDetails: (() -> Unit)?,
): List<CustomAccessibilityAction> {
    val actions =
        listOf(
            R.string.card_open_action to onOpen,
            R.string.card_close_action to onClose,
            R.string.card_stop_action to onStop,
        ).map { (label, action) ->
            CustomAccessibilityAction(stringResource(label)) {
                action()
                true
            }
        }
    return actions + listOfNotNull(onOpenDetails?.let { detailsAction(it) })
}

// The closed part from the top, with its lower edge drawn across the card.
private fun DrawScope.drawCoverBand(closed: Float, band: Color, edge: Color) {
    if (closed <= 0f) return
    val height = size.height * closed
    drawRect(color = band, size = Size(width = size.width, height = height))
    val line = Strokes.coverEdge.toPx()
    drawRect(color = edge, topLeft = Offset(x = 0f, y = height - line), size = Size(width = size.width, height = line))
}

private const val FULL = 100

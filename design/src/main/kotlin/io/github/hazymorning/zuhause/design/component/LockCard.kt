package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Timing

/**
 * The card of a lock (components 3.13), operated by hold only: a hold from locked calls [onUnlock],
 * from unlocked, open or jammed [onLock]; a tap explains. A lock that [needsCode] opens the hold
 * confirm sheet at the end of the hold instead, as TalkBack's actions and other services always do
 * ([onOpenHoldConfirm]). While pending, [position] is the command's expectation (Locking, Unlocking).
 */
@Composable
public fun LockCard(
    name: String,
    size: CardSize,
    position: LockPosition,
    needsCode: Boolean,
    onLock: () -> Unit,
    onUnlock: () -> Unit,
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
    val current by rememberUpdatedState(position)
    LockCardContent(
        name = name,
        size = size,
        position = position,
        condition =
        CardCondition(
            isUnavailable = isUnavailable,
            isDisabled = isDisabled,
            isError = isError,
            isPending = isPending,
        ),
        message = rememberCardMessage(),
        holdState = holdState,
        onComplete = {
            // This position is the one at touch-down; nothing is sent if the lock got there meanwhile.
            val unlocks = position == LockPosition.Locked
            val isThere = if (unlocks) current in openPositions else current == LockPosition.Locked
            when {
                isThere -> Unit
                needsCode -> onOpenHoldConfirm()
                unlocks -> onUnlock()
                else -> onLock()
            }
        },
        onOpenHoldConfirm = onOpenHoldConfirm,
        onOpenUnavailable = onOpenUnavailable,
        onEdit = onEdit,
        edit = edit,
        modifier = modifier,
        room = room,
        image = image,
        interactionSource = interactionSource ?: remember { MutableInteractionSource() },
    )
}

@Composable
internal fun LockCardContent(
    name: String,
    size: CardSize,
    position: LockPosition,
    condition: CardCondition,
    message: CardMessage,
    holdState: HoldState,
    onComplete: () -> Unit,
    onOpenHoldConfirm: () -> Unit,
    onOpenUnavailable: () -> Unit,
    onEdit: (() -> Unit)?,
    modifier: Modifier = Modifier,
    edit: CardEdit = CardEdit.resting(name = name, size = size),
    room: String? = null,
    image: ImageBitmap? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val view = LocalView.current
    val isLocked = position in lockedPositions
    val isMoving = position == LockPosition.Locking || position == LockPosition.Unlocking
    val unlocks = position == LockPosition.Locked
    val holdText =
        stringResource(if (unlocks) R.string.card_lock_hold_unlock else R.string.card_lock_hold_lock)
    val line = lockLine(position = position, condition = condition, isHolding = holdState.isHolding)
    // A jammed lock looks like an error, without the error's haptic: Home Assistant reports it.
    val shown =
        CardCondition(
            isUnavailable = condition.isUnavailable,
            isDisabled = condition.isDisabled,
            isError = condition.isError || position == LockPosition.Jammed,
            isPending = condition.isPending || isMoving,
        )
    val trackColours = holdTrackColours(isLit = !isLocked)
    ErrorHaptic(condition.isError)
    ControlCard(
        name = name,
        icon = if (isLocked) R.drawable.icon_lock_closed else R.drawable.icon_lock_open,
        size = drawnSize(size.atMost(CardSize.Wide)),
        colours = rememberCardColours(fill = if (isLocked) CardFill.Unlit else CardFill.Lit, condition = shown),
        condition = shown,
        line = line.shown(message = message, room = room),
        interactionSource = interactionSource,
        semantics =
        holdSurfaceSemantics(
            name = name,
            room = room,
            state = message.text ?: line.text,
            holdLabel =
            stringResource(if (unlocks) R.string.card_unlock_action else R.string.card_lock_action),
            onOpenHoldConfirm = onOpenHoldConfirm,
            onEdit = onEdit,
            condition = shown,
        ),
        onEdit = onEdit,
        edit = edit,
        modifier =
        modifier.holdInput(
            state = holdState,
            isHoldable = shown.isOperable && !shown.isPending,
            margin = if (position == LockPosition.Locked) Timing.unlockHoldMargin else Timing.lockHoldMargin,
            onExplain = {
                message.explainHold(
                    condition = shown,
                    view = view,
                    text = holdText,
                    onOpenUnavailable = onOpenUnavailable,
                )
            },
            onComplete = onComplete,
            edit = edit,
            interactionSource = interactionSource,
        ),
        image = image,
        drawOver = { drawHoldTrack(state = holdState, colours = trackColours) },
    )
}

private val openPositions = setOf(LockPosition.Unlocked, LockPosition.Open)

// Locking shows the target state, locked; unlocking shows unlocked.
private val lockedPositions = setOf(LockPosition.Locked, LockPosition.Locking, LockPosition.Jammed)

@Composable
private fun lockLine(position: LockPosition, condition: CardCondition, isHolding: Boolean): StateLine =
    when {
        condition.isUnavailable -> StateLine(text = stringResource(R.string.card_unavailable))
        isHolding -> StateLine(text = stringResource(R.string.card_lock_keep_holding))
        condition.isError -> StateLine(text = stringResource(R.string.card_error), isError = true)
        else -> lockPositionLine(position = position, isPending = condition.isPending)
    }

@Composable
private fun lockPositionLine(position: LockPosition, isPending: Boolean): StateLine =
    when (position) {
        LockPosition.Locked -> {
            if (isPending) {
                StateLine(
                    text = stringResource(R.string.card_lock_locking),
                    isPending = true,
                )
            } else {
                StateLine(text = stringResource(R.string.card_lock_locked))
            }
        }

        LockPosition.Unlocked -> {
            if (isPending) {
                StateLine(
                    text = stringResource(R.string.card_lock_unlocking),
                    isPending = true,
                )
            } else {
                StateLine(text = stringResource(R.string.card_lock_unlocked))
            }
        }

        LockPosition.Open -> {
            StateLine(text = stringResource(R.string.card_lock_open))
        }

        LockPosition.Locking -> {
            StateLine(text = stringResource(R.string.card_lock_locking), isPending = true)
        }

        LockPosition.Unlocking -> {
            StateLine(text = stringResource(R.string.card_lock_unlocking), isPending = true)
        }

        LockPosition.Jammed -> {
            StateLine(text = stringResource(R.string.card_lock_jammed), isError = true)
        }
    }

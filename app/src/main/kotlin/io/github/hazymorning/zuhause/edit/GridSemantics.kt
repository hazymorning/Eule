package io.github.hazymorning.zuhause.edit

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import io.github.hazymorning.zuhause.R

/**
 * What TalkBack reaches of a card in edit mode instead of its own controls: its name, a tap that changes it or, when it
 * [isRemoved], brings it back, and the moves and the removal its grid offers.
 */
@Composable
internal fun <K : Any> Modifier.editSemantics(
    key: K,
    state: ReorderState<K>,
    edit: GridEdit<K>,
    isRemoved: Boolean,
): Modifier {
    val change = stringResource(if (isRemoved) R.string.edit_restore_action else R.string.edit_change_action)
    val removed = stringResource(R.string.edit_removed)
    val remove = stringResource(R.string.edit_remove_action)
    val moves = moveLabels()
    return clearAndSetSemantics {
        contentDescription = edit.label(key)
        if (isRemoved) stateDescription = removed
        onClick(label = change) {
            edit.actions.onTap(key)
            true
        }
        val removal =
            edit.actions.onRemove?.let { onRemove ->
                CustomAccessibilityAction(remove) {
                    onRemove(key)
                    true
                }
            }
        val moving = moveActions(key = key, shown = state.shown, edit = edit, labels = moves)
        customActions = moving + listOfNotNull(removal)
    }
}

/** An item that holds cards of its own keeps their semantics, and offers its moves. */
@Composable
internal fun <K : Any> Modifier.holderSemantics(key: K, state: ReorderState<K>, edit: GridEdit<K>): Modifier {
    val moves = moveLabels()
    return semantics { customActions = moveActions(key = key, shown = state.shown, edit = edit, labels = moves) }
}

@Composable
private fun moveLabels(): Pair<String, String> =
    stringResource(R.string.edit_move_earlier_action) to stringResource(R.string.edit_move_later_action)

// Move earlier and Move later, where [key] can move so in [shown]; [labels] name them.
private fun <K : Any> moveActions(
    key: K,
    shown: List<K>,
    edit: GridEdit<K>,
    labels: Pair<String, String>,
): List<CustomAccessibilityAction> {
    val onMove = edit.actions.onMove ?: return emptyList()
    val index = shown.indexOf(key)
    return listOfNotNull(
        CustomAccessibilityAction(labels.first) {
            moveBy(onMove = onMove, shown = shown, key = key, by = -1)
        }.takeIf { index > 0 },
        CustomAccessibilityAction(labels.second) {
            moveBy(onMove = onMove, shown = shown, key = key, by = 1)
        }.takeIf { index < shown.lastIndex },
    )
}

// Moves [key] one place [by] in [shown], as a drop there would.
private fun <K : Any> moveBy(onMove: (K, K?, K?) -> Unit, shown: List<K>, key: K, by: Int): Boolean {
    val index = shown.indexOf(key) + by
    val moved = (shown - key).toMutableList().apply { add(index, key) }
    onMove(key, moved.getOrNull(index + 1), moved.getOrNull(index - 1))
    return true
}

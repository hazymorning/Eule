package io.github.hazymorning.zuhause.edit

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import io.github.hazymorning.zuhause.design.theme.Motion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * The cards of a grid on their way out: each fades where it was, then gives up its place, so the others close up
 * after it. One that comes back before it is gone, as after Undo, stays.
 */
@Stable
internal class LeavingCards<K : Any>(private val scope: CoroutineScope) {
    private val cards = mutableStateMapOf<K, Leaving>()

    /** [key] was taken out: it starts to fade; false while it is fading already. */
    fun leave(key: K): Boolean {
        if (key in cards) return false
        val leave = Leaving()
        cards[key] = leave
        scope.launch {
            leave.fade.animateTo(0f, Motion.fade())
            if (cards[key] === leave) cards.remove(key)
        }
        return true
    }

    /** How much of [key] shows while it fades out. */
    fun alphaOf(key: K): Float = cards[key]?.run { fade.value } ?: 1f

    /** The screen gave [items]: a card that left them and came back stops fading. */
    fun given(items: List<K>) {
        val back = cards.filter { (key, leave) -> key in items && leave.hasLeft }.keys
        cards.forEach { (key, leave) -> if (key !in items) leave.hasLeft = true }
        back.forEach(cards::remove)
    }

    /** [items] with each card that is fading out where it was in [shown], after the card it followed. */
    fun around(items: List<K>, shown: List<K>): List<K> {
        if (cards.isEmpty()) return items
        val result = items.toMutableList()
        shown.forEachIndexed { index, key ->
            if (key in cards && key !in result) {
                val before = shown.take(index).lastOrNull { it in result }
                result.add(before?.let { result.indexOf(it) + 1 } ?: 0, key)
            }
        }
        return result
    }

    // A card on its way out: its fade, and whether it has left the screen's items yet.
    private class Leaving {
        val fade: Animatable<Float, AnimationVector1D> = Animatable(1f)
        var hasLeft: Boolean = false
    }
}

package io.github.hazymorning.zuhause.design.control

/**
 * One adjustment of a control: the value reported before it, the user's value, whether the finger is still down, and
 * once it lifted, the value reported then. Compared by identity, so that each change restarts the hold.
 */
internal class Adjustment<T>(val before: T, val value: T, val isDown: Boolean, val lifted: T? = null) {
    // A report after the finger lifted that is neither the old value nor one a preview caused before the lift.
    fun isSettledBy(reported: T): Boolean = !isDown && reported != before && reported != lifted
}

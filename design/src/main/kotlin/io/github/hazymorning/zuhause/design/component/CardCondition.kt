package io.github.hazymorning.zuhause.design.component

/**
 * Which of the cross-cutting states of components 0.1 a card shows, by their precedence:
 * unavailable, then disabled, then error, then pending.
 */
internal class CardCondition(
    isUnavailable: Boolean = false,
    isDisabled: Boolean = false,
    isError: Boolean = false,
    isPending: Boolean = false,
) {
    val isUnavailable: Boolean = isUnavailable
    val isDisabled: Boolean = !isUnavailable && isDisabled
    val isError: Boolean = !isUnavailable && !isDisabled && isError
    val isPending: Boolean = !isUnavailable && !isDisabled && !isError && isPending

    /** Whether the card takes its commands: neither unavailable nor disabled. */
    val isOperable: Boolean get() = !isUnavailable && !isDisabled
}

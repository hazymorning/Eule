package io.github.hazymorning.zuhause.design.card

/**
 * A brightness, volume or position that a card or row shows as a slider. A [isProtected] level, a speaker's volume,
 * moves only after a brief hold wherever it shows, so a scroll or a tap that lands on it never makes a speaker loud.
 */
public data class CardLevel(
    public val value: Float,
    public val valueText: String,
    public val onChange: (Float) -> Unit,
    public val onChangeFinished: () -> Unit,
    public val isProtected: Boolean = false,
)

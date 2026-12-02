package io.github.hazymorning.zuhause.design.card

/** A brightness, volume or position that a card or row shows as a slider. */
public data class CardLevel(
    public val value: Float,
    public val valueText: String,
    public val onChange: (Float) -> Unit,
    public val onChangeFinished: () -> Unit,
)

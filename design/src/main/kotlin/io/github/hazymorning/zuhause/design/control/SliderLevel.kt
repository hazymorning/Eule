package io.github.hazymorning.zuhause.design.control

/**
 * A volume, or another level a slider sets, with its [value] from 0 to 1 and the words for it ([valueText]). A
 * [isProtected] level, a speaker's volume, moves only after a brief hold wherever it shows, so a scroll or a tap that
 * lands on it never makes a speaker loud.
 */
public data class SliderLevel(
    public val value: Float,
    public val valueText: String,
    public val onChange: (Float) -> Unit,
    public val onChangeFinished: () -> Unit,
    public val isProtected: Boolean = false,
)

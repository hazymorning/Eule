package io.github.hazymorning.zuhause.design.control

/** How a chip stands out. */
public enum class ChipTone {
    /** Soft accent: "All off" on a room's light card, "Check" for updates. */
    Soft,

    /** Solid accent: the one main action of a header, such as "All off" on Lights. */
    Solid,

    /** Muted surface: an action that is not the obvious next step. */
    Quiet,
}

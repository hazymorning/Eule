package io.github.hazymorning.zuhause.design.control

/** How a chip stands out. */
public enum class ChipTone {
    /** A control's face, its words in the primary ink: a short action, such as "Check" for updates. */
    Quiet,

    /** The accent: the chosen one of a row of chips, such as the room a device is in. */
    Solid,

    /** The primary ink on the page: the one chip that ends a mode, such as "Done" in edit mode. */
    Inverted,
}

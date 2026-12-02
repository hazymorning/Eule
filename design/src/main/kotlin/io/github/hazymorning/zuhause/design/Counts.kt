package io.github.hazymorning.zuhause.design

/** Counts the layout and the screens use (foundations 11.4). */
public object Counts {
    /** Favourites on Home; more show only when more cards are pinned. */
    public val favouriteSlots: Int = 4

    /** From this many visible cards a room shows one group per topic. */
    public val groupingMinCards: Int = 7

    /** "All rooms" is offered from this many visible rooms. */
    public val allRoomsFrom: Int = 6

    /** Parts the status line shows. */
    public val statusParts: Int = 3

    /** Parts the status line shows from `TextStyles.scaleFewerStatusParts`. */
    public val statusPartsScaled: Int = 2

    /** Most forecast days in the weather block. */
    public val forecastDays: Int = 5

    /** Device names a proposed room's line shows before it counts the rest (screens 8). */
    public val proposalNames: Int = 2

    /** A device's name or what it plays wraps to two lines at most. */
    public val nameLines: Int = 2

    /** Climate modes in one tray of a thermostat's sheet. */
    public val modesPerTray: Int = 3
}

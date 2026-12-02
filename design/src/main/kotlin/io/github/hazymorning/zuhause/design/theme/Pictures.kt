package io.github.hazymorning.zuhause.design.theme

/** How a room's area picture is kept on the phone. */
public object Pictures {
    /** The long side of the stored picture, in pixels: sharp on a large phone's full width. */
    public val storedLongSide: Int = 1440

    /** The JPEG quality of the stored picture. */
    public val storedQuality: Int = 90

    /** How many decoded covers stay in memory, so a cover shown once appears at once when it shows again. */
    public val coversKept: Int = 12

    /** How many cameras' last stills stay in memory, so a camera's sheet opens on what its card showed. */
    public val stillsKept: Int = 8

    /** The long side a picked photo is opened at to choose its part: twice the stored one, so the part stays sharp. */
    public val pickedLongSide: Int = 2880

    /** Where the chosen part of a picked photo starts, across and down: its middle. */
    public val cropStart: Float = 0.5f
}

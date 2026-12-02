package io.github.hazymorning.zuhause.design.theme

/** How a room's area picture is kept on the phone. */
public object Pictures {
    /** The long side of the stored picture, in pixels: sharp on a large phone's full width. */
    public val storedLongSide: Int = 1440

    /** The JPEG quality of the stored picture. */
    public val storedQuality: Int = 90

    /** How many decoded covers stay in memory, so a cover shown once appears at once when it shows again. */
    public val coversKept: Int = 12
}

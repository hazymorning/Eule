package io.github.hazymorning.zuhause.design.theme

/** How a room's area picture is kept on the phone. */
public object Pictures {
    /** The long side of the stored picture, in pixels: sharp on a large phone's full width. */
    public val storedLongSide: Int = 1440

    /** The JPEG quality of the stored picture. */
    public val storedQuality: Int = 90

    /**
     * How many bytes of decoded room pictures stay in memory, so that a room's picture shown once is there at once
     * when Home or the room shows again, instead of fading in after every return.
     */
    public val roomsKept: Int = 32 * 1024 * 1024

    /**
     * By how much a room's picture is decoded smaller for its card and tile than for the room's head: they are less
     * than half as wide, and a picture a quarter the size is decoded, and shows, that much sooner as the app starts.
     */
    public val cardSample: Int = 2

    /** How many decoded covers stay in memory, so a cover shown once appears at once when it shows again. */
    public val coversKept: Int = 12

    /** The side, in pixels, a cover is scaled down to before it is asked what colour it is about. */
    public val coverSample: Int = 24

    /** How many cameras' last stills stay in memory, so a camera's sheet opens on what its card showed. */
    public val stillsKept: Int = 8

    /** The long side a picked photo is opened at to choose its part: twice the stored one, so the part stays sharp. */
    public val pickedLongSide: Int = 2880

    /** Where the chosen part of a picked photo starts, across and down: its middle. */
    public val cropStart: Float = 0.5f
}

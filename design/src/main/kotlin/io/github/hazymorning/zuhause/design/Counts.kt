package io.github.hazymorning.zuhause.design

/** Counts the layout and the screens use (foundations 11.4). */
public object Counts {
    /**
     * Favourites on Home as a grid, as a row, and as icons, two rows of them; more show only on the page of all of
     * them.
     */
    public val favouriteSlots: Int = 4
    public val favouriteRowSlots: Int = 8
    public val favouriteIconSlots: Int = 6

    /** The days of the forecast in sight at once on Home, and the most the weather's sheet lists. */
    public val forecastDays: Int = 5

    /** The hours the weather sheet's hourly forecast shows from the hour now: the day ahead. */
    public val forecastHours: Int = 24

    /** Device names a proposed room's line shows before it counts the rest (screens 8). */
    public val proposalNames: Int = 2

    /** A device's name or what it plays wraps to two lines at most. */
    public val nameLines: Int = 2

    /**
     * The keys a row of a sheet holds at most, as glyphs side by side: so many keep room around each on the smallest
     * phone, such as a blind's Open, Stop and Shut.
     */
    public val sheetActions: Int = 3

    /**
     * The further actions a sheet's foot holds at most, in their words side by side over the one it is there for: two
     * keep their words whole on the smallest phone, such as a robot vacuum's Dock and Locate.
     */
    public val footActions: Int = 2

    /** Cards to a row of a grid, where they fit. */
    public val gridColumns: Int = 2

    /** Icons to a row of a section that shows its cards as icons over their names, where they fit. */
    public val iconColumns: Int = 3

    /**
     * The cards a section of Home or of a room shows in its grid before the rest are unfolded: these, and any that
     * share the last one's row.
     */
    public val sectionCards: Int = 4

    /** Matches the search of Add card lists at most; a longer search narrows them. */
    public val searchResults: Int = 40
}

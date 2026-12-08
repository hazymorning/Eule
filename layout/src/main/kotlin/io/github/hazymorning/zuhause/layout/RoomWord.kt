package io.github.hazymorning.zuhause.layout

/**
 * The words of one word class in both languages, written naturally ("Küche", "Gäste-WC"). [name] is the class's room
 * name in the server language when that is English or German, else in the UI language. A class [isOutdoors] where its
 * rooms lie outside, as a garden does, so that what they measure is no room's temperature.
 */
public data class RoomWord(
    public val classId: String,
    public val name: String,
    public val words: List<String>,
    public val stems: List<String>,
    public val isOutdoors: Boolean = false,
)

package io.github.hazymorning.zuhause.layout

/**
 * The words of one word class in both languages, written naturally ("Küche", "Gäste-WC"). [name] is the class's room
 * name in the server language when that is English or German, else in the UI language.
 */
public data class RoomWord(
    public val classId: String,
    public val name: String,
    public val words: List<String>,
    public val stems: List<String>,
)

package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.recordedHome
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** The homes as recorded, read once: [Home] is immutable, so the tests share them. */
internal val tidy: Home by lazy { recordedHome("tidy") }
internal val grown: Home by lazy { recordedHome("grown") }

/** What self-setup gets from the app: the word lists from the app's resources, the specification's starting values. */
internal fun inputFor(home: Home, use: UseRecord = UseRecord()): SetupInput {
    val local = if (home.language == "de") german else english
    val both = { key: String -> english.getValue(key) + german.getValue(key) }
    val classes = english.keys.mapNotNull(classKey::matchEntire).map { it.groupValues.last() }
    val words =
        classes.map { id ->
            val name = local.getValue("room_word_${id}_name").single()
            val stems = both("room_word_${id}_stems")
            RoomWord(classId = id, name = name, words = both("room_word_${id}_words"), stems = stems)
        }
    val wide = setOf(CardType.Media, CardType.Camera)
    val large = setOf(CardType.Light, CardType.Climate, CardType.Media, CardType.Camera)
    val wideOrSmall = setOf(CardSize.Small, CardSize.Wide)
    val sizes =
        SizeRules(
            generated = CardType.entries.associateWith { if (it in wide) CardSize.Wide else CardSize.Small },
            allowed = CardType.entries.associateWith { if (it in large) CardSize.entries.toSet() else wideOrSmall },
        )
    return SetupInput(
        createdRooms = emptyList(),
        proposal = null,
        use = use,
        roomWords = words,
        leftOutWords = LeftOutWords(words = both("card_left_out_words"), phrases = both("card_left_out_phrases")),
        sizeRules = sizes,
        favouriteSlots =
        mapOf(SectionForm.Grid to 4, SectionForm.Row to 8, SectionForm.Icons to 6, SectionForm.Buttons to 6),
    )
}

private val english by lazy { resources("values") }
private val german by lazy { resources("values-de") }

// Each string and string array of the word resources in one values directory, by name.
private fun resources(directory: String): Map<String, List<String>> {
    val file = File(System.getProperty("resources"), "$directory/room_words.xml")
    val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
    val nodes = document.documentElement.childNodes
    val elements = (0 until nodes.length).mapNotNull { nodes.item(it) as? Element }
    return elements.associate { element ->
        val items = element.getElementsByTagName("item")
        val arrayItems = (0 until items.length).map { items.item(it).textContent }
        val values = if (element.tagName == "string") listOf(element.textContent) else arrayItems
        element.getAttribute("name") to values
    }
}

private val classKey = Regex("room_word_(.+)_name")

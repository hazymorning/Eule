package io.github.hazymorning.zuhause.room

import io.github.hazymorning.zuhause.design.icon.Glyph
import java.util.Locale

/**
 * The glyph a room's card shows in its top corner: by the [icon] chosen for the room in Home Assistant, such as
 * "mdi:bed-king", where it tells a kind of room, else by the first of its [names] that does, its name in the app
 * before Home Assistant's, its aliases and its id, so that "Gästebad" shows a bath and "Arbeitszimmer" a laptop. A room
 * that tells nothing shows the sofa of every room ([Glyph.Room]).
 */
internal fun roomGlyph(icon: String?, names: List<String>): Glyph =
    icon?.substringAfter(':')?.let(::kindOf)?.glyph
        ?: names.firstNotNullOfOrNull(::kindOf)?.glyph
        ?: Glyph.Room

// A kind of room and how its names and icons tell it: a word that holds one of its [parts], as "Gästebad" holds "bad",
// or that is one of its [words], which are too short to look for inside others, as "car" is in "Oscar".
private class RoomKind(val glyph: Glyph, val parts: List<String>, val words: List<String> = emptyList())

// The first kind any word of [text] tells, the kinds in their order.
private fun kindOf(text: String): RoomKind? {
    val words = text.lowercase(Locale.ROOT).split(BETWEEN_WORDS).filter { it.isNotEmpty() }
    return kinds.firstOrNull { kind -> words.any { word -> word in kind.words || kind.parts.any { it in word } } }
}

// What stands between the words of a name or an icon: anything but a letter or a figure, an umlaut being a letter.
private val BETWEEN_WORDS = Regex("""[^\p{L}\p{N}]+""")

// In the order that settles a name that tells more than one: a "Schwimmbad" is a pool before it is a bath, a
// "Waschküche" washes, a "Fitnessecke" is no place to eat, a "Speisekammer" keeps food before it stores, a "Gästebad"
// is a bath, a "Wohnung" a home and a "Wohnküche" a kitchen. The sofa comes last: a room that tells nothing shows it,
// and an icon of a sofa says as much.
private val kinds =
    listOf(
        RoomKind(
            Glyph.Pool,
            parts = listOf("pool", "schwimm", "swim", "sauna", "wellness", "jacuzzi"),
            words = listOf("spa", "tub"),
        ),
        RoomKind(Glyph.Bath, parts = listOf("bad", "bath", "dusch", "shower")),
        RoomKind(Glyph.Toilet, parts = listOf("toilet", "wc"), words = listOf("klo")),
        RoomKind(
            Glyph.Washer,
            parts = listOf("wasch", "laundry", "hauswirtschaft", "hausarbeit", "hwr", "washing", "tumble", "bügel"),
        ),
        RoomKind(
            Glyph.Gym,
            parts = listOf("fitness", "sport", "dumbbell", "workout", "training", "turnhalle", "yoga", "weight"),
            words = listOf("gym"),
        ),
        RoomKind(
            Glyph.Dining,
            parts =
            listOf(
                "esszimmer", "essbereich", "essecke", "essplatz", "esstisch", "speisezimmer", "speisesaal", "dining",
                "silverware",
            ),
            words = listOf("table"),
        ),
        RoomKind(
            Glyph.Kitchen,
            parts = listOf("küche", "kueche", "kitchen", "koch", "speisekammer", "pantry", "stove", "fridge"),
            words = listOf("chef", "coffee"),
        ),
        RoomKind(Glyph.Toys, parts = listOf("kind", "kids", "baby", "nursery", "teddy", "child", "spielzimmer", "toy")),
        RoomKind(
            Glyph.Bed,
            parts = listOf("schlaf", "bedroom", "gäste", "gaeste", "guest", "sleep", "eltern", "master"),
            words = listOf("bed"),
        ),
        RoomKind(
            Glyph.Workshop,
            parts = listOf("werkstatt", "werkraum", "workshop", "hobby", "bastel", "hammer", "tools"),
        ),
        RoomKind(
            Glyph.Office,
            parts = listOf("büro", "buero", "office", "arbeit", "laptop", "desk", "monitor", "computer", "study"),
        ),
        RoomKind(
            Glyph.Tv,
            parts =
            listOf("kino", "cinema", "theater", "theatre", "television", "fernseh", "media", "medien", "gaming"),
            words = listOf("tv", "film"),
        ),
        RoomKind(Glyph.Music, parts = listOf("musik", "music", "piano", "klavier", "guitar", "gitarre", "tonstudio")),
        RoomKind(
            Glyph.Library,
            parts = listOf("bibliothek", "library", "bücher", "buecher", "book", "lese", "reading"),
        ),
        RoomKind(
            Glyph.Closet,
            parts = listOf("ankleide", "umkleide", "closet", "wardrobe", "kleider", "hanger", "shirt"),
        ),
        RoomKind(
            Glyph.DoorOpen,
            parts =
            listOf(
                "flur", "diele", "hall", "eingang", "entrance", "entry", "windfang", "treppe", "stair", "door",
                "corridor", "garderobe", "foyer", "gang", "tür",
            ),
        ),
        RoomKind(
            Glyph.Car,
            parts = listOf("garage", "carport", "stellplatz", "parkplatz", "einfahrt", "driveway"),
            words = listOf("car", "auto"),
        ),
        RoomKind(
            Glyph.WeatherSunny,
            parts =
            listOf("terrass", "balkon", "balcony", "patio", "veranda", "porch", "loggia", "wintergarten", "beach"),
            words = listOf("deck"),
        ),
        RoomKind(
            Glyph.Garden,
            parts =
            listOf(
                "garten", "garden", "hof", "yard", "rasen", "lawn", "wiese", "tree", "baum", "flower", "blume",
                "grass", "outdoor", "draußen", "draussen", "außen", "aussen", "greenhouse", "gewächshaus",
            ),
        ),
        RoomKind(
            Glyph.Storage,
            parts =
            listOf(
                "keller", "basement", "cellar", "abstell", "lager", "dachboden", "speicher", "attic", "storage",
                "archive", "package", "vorrat", "schuppen", "kammer",
            ),
            words = listOf("shed"),
        ),
        RoomKind(
            Glyph.Heating,
            parts = listOf("heiz", "heating", "boiler", "kamin", "fireplace", "radiator", "furnace", "ofen"),
            words = listOf("fire"),
        ),
        RoomKind(Glyph.Energy, parts = listOf("technik", "server", "elektro", "hausanschluss", "network", "netzwerk")),
        RoomKind(
            Glyph.Home,
            parts = listOf("haus", "house", "home", "wohnung", "apartment", "geschoss", "etage", "stockwerk"),
        ),
        RoomKind(Glyph.Room, parts = listOf("wohn", "living", "lounge", "sofa", "couch", "stube", "salon")),
    )

package io.github.hazymorning.zuhause

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import androidx.annotation.ArrayRes
import io.github.hazymorning.zuhause.layout.LeftOutWords
import io.github.hazymorning.zuhause.layout.RoomWord
import java.util.Locale

/**
 * The word lists self-setup reads, from `room_words.xml` in English and German, merged per class. Each class is named
 * in English, in German, and in the app's language for a home in any other language.
 */
class SetupWords(
    private val english: List<RoomWord>,
    private val german: List<RoomWord>,
    private val isGermanApp: Boolean,
    val leftOutWords: LeftOutWords,
) {
    /** The room words for a home in [language]; the same instance for the same names. */
    fun roomWords(language: String): List<RoomWord> =
        when (Locale.forLanguageTag(language).language) {
            Locale.GERMAN.language -> german
            Locale.ENGLISH.language -> english
            else -> if (isGermanApp) german else english
        }
}

/** Reads the word lists; resources are read from disk, so call it off the main thread. */
fun Context.setupWords(): SetupWords {
    val english = resourcesIn(Locale.ENGLISH)
    val german = resourcesIn(Locale.GERMAN)
    val both = { id: Int -> english.getStringArray(id).toList() + german.getStringArray(id) }
    val classes =
        resources
            .resourceIds(R.array.room_word_class_names)
            .zip(resources.resourceIds(R.array.room_word_class_words))
            .zip(resources.resourceIds(R.array.room_word_class_stems))
    val named = { localised: Resources ->
        classes.map { (nameAndWords, stems) ->
            val (name, words) = nameAndWords
            val classId = resources.getResourceEntryName(name).removePrefix(PREFIX).removeSuffix(SUFFIX)
            RoomWord(
                classId = classId,
                name = localised.getString(name),
                words = both(words),
                stems = both(stems),
                isOutdoors = classId in OUTDOORS,
            )
        }
    }
    return SetupWords(
        english = named(english),
        german = named(german),
        isGermanApp = resources.configuration.locales[0].language == Locale.GERMAN.language,
        leftOutWords =
        LeftOutWords(words = both(R.array.card_left_out_words), phrases = both(R.array.card_left_out_phrases)),
    )
}

// Reads the other language's words; the app's own locale never changes, and the app ships as one APK, not a bundle.
@SuppressLint("AppBundleLocaleChanges")
private fun Context.resourcesIn(locale: Locale): Resources =
    createConfigurationContext(Configuration(resources.configuration).apply { setLocale(locale) }).resources

@Suppress("MissingUseCall") // A typed array is closeable only from Android 12; recycle is how it is closed before.
private fun Resources.resourceIds(@ArrayRes id: Int): List<Int> {
    val array = obtainTypedArray(id)
    return try {
        List(array.length()) { array.getResourceId(it, 0) }
    } finally {
        array.recycle()
    }
}

private const val PREFIX = "room_word_"
private const val SUFFIX = "_name"

// The classes whose rooms lie outdoors: what they measure is the weather's, so Home's temperature inside leaves it out.
private val OUTDOORS = setOf("garden", "terrace", "balcony")

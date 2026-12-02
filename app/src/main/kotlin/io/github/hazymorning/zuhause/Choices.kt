package io.github.hazymorning.zuhause

import android.annotation.SuppressLint
import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import android.view.ContextThemeWrapper
import androidx.core.content.edit
import io.github.hazymorning.zuhause.settings.Language

/**
 * The language chosen in Settings. It is part of the configuration, so every text, date and number follows it, and a
 * change recreates the activity at once. Android keeps it from Android 13 on, where its own app language setting shows
 * it too; on older versions the choice is stored here and [applyTo] lays it over the activity's configuration.
 */
class Choices(private val context: Context) {
    private val stored = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    val language: Language
        get() {
            val tag =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.getSystemService(LocaleManager::class.java).applicationLocales[0]?.language
                } else {
                    stored.getString(LANGUAGE, null)
                }
            return Language.entries.find { it.tag != null && it.tag == tag } ?: Language.System
        }

    /** Speaks [language] from now on, [activity] at once. */
    fun choose(language: Language, activity: Activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Android stores it and changes the configuration, which recreates the activity.
            activity.getSystemService(LocaleManager::class.java).applicationLocales = language.locales
        } else {
            stored.edit { putString(LANGUAGE, language.tag) }
            activity.recreate()
        }
    }

    /**
     * Lays the choices Android does not keep on this version over [activity]'s configuration, before anything reads
     * its resources. Dates and numbers formatted outside the configuration follow the language too.
     */
    @SuppressLint("AppBundleLocaleChanges") // The app ships as one APK with every language, not as a bundle.
    fun applyTo(activity: ContextThemeWrapper) {
        val override = Configuration()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            val locales = language.locales
            LocaleList.setDefault(if (locales.isEmpty) Resources.getSystem().configuration.locales else locales)
            if (!locales.isEmpty) override.setLocales(locales)
        }
        if (override != Configuration()) activity.applyOverrideConfiguration(override)
    }
}

private val Language.locales: LocaleList
    get() = tag?.let(LocaleList::forLanguageTags) ?: LocaleList.getEmptyLocaleList()

private const val FILE = "choices"
private const val LANGUAGE = "language"

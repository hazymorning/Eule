package io.github.hazymorning.zuhause

import android.annotation.SuppressLint
import android.app.Activity
import android.app.LocaleManager
import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import android.view.ContextThemeWrapper
import androidx.core.content.edit
import io.github.hazymorning.zuhause.settings.Appearance
import io.github.hazymorning.zuhause.settings.Language

/**
 * The language and the appearance chosen in Settings. Both are part of the configuration, so every text, date, number,
 * colour and picture follows them, and a change recreates the activity at once. Android keeps the language from
 * Android 13 on, where its own app language setting shows it too, and the appearance from Android 12 on, where its
 * splash screen follows it; on older versions the choice is stored here and [applyTo] lays it over the activity's
 * configuration.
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

    val appearance: Appearance
        get() = Appearance.entries.find { it.name == stored.getString(APPEARANCE, null) } ?: Appearance.System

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

    /** Looks as [appearance] says from now on, [activity] at once. */
    fun choose(appearance: Appearance, activity: Activity) {
        stored.edit { putString(APPEARANCE, appearance.name) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Android stores it too and changes the configuration where the night mode changes, which recreates the
            // activity.
            activity.getSystemService(UiModeManager::class.java).setApplicationNightMode(appearance.nightMode)
        } else {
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
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) appearance.uiMode?.let { override.uiMode = it }
        if (override != Configuration()) activity.applyOverrideConfiguration(override)
    }
}

private val Language.locales: LocaleList
    get() = tag?.let(LocaleList::forLanguageTags) ?: LocaleList.getEmptyLocaleList()

private val Appearance.nightMode: Int
    get() =
        when (this) {
            Appearance.System -> UiModeManager.MODE_NIGHT_AUTO
            Appearance.Light -> UiModeManager.MODE_NIGHT_NO
            Appearance.Dark -> UiModeManager.MODE_NIGHT_YES
        }

// The night half of a configuration's UI mode; its type half stays undefined, so the activity's own stays.
private val Appearance.uiMode: Int?
    get() =
        when (this) {
            Appearance.System -> null
            Appearance.Light -> Configuration.UI_MODE_NIGHT_NO
            Appearance.Dark -> Configuration.UI_MODE_NIGHT_YES
        }

private const val FILE = "choices"
private const val LANGUAGE = "language"
private const val APPEARANCE = "appearance"

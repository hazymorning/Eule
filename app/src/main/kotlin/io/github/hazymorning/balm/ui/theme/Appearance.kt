package io.github.hazymorning.balm.ui.theme

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import io.github.hazymorning.balm.AppGraph
import io.github.hazymorning.balm.data.LanguageChoice
import io.github.hazymorning.balm.data.Settings
import io.github.hazymorning.balm.data.ThemeChoice
import java.util.Locale

/**
 * Android 13 and newer keep the app's language themselves. Before that, and for light or dark, the app overrides the
 * configuration the system gives it, which the dashboard's page follows too.
 */
object Appearance {
    fun override(base: Configuration, settings: Settings): Configuration = Configuration().apply {
        val night = when (settings.theme) {
            ThemeChoice.LIGHT -> Configuration.UI_MODE_NIGHT_NO
            ThemeChoice.DARK -> Configuration.UI_MODE_NIGHT_YES
            ThemeChoice.SYSTEM -> null
        }
        if (night != null) uiMode = (base.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or night
        val tag = settings.language.tag
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU && tag != null) setLocale(Locale.forLanguageTag(tag))
    }

    fun localized(context: Context, settings: Settings): Context {
        val tag = settings.language.tag
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU || tag == null) return context
        val config = Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag(tag)) }
        return context.createConfigurationContext(config)
    }

    fun language(context: Context, settings: Settings): LanguageChoice {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return settings.language
        val locales = context.getSystemService(LocaleManager::class.java)?.applicationLocales
        val tag = locales?.takeIf { !it.isEmpty }?.get(0)?.language
        return LanguageChoice.entries.firstOrNull { it.tag != null && it.tag == tag } ?: LanguageChoice.SYSTEM
    }

    fun setLanguage(activity: Activity, graph: AppGraph, choice: LanguageChoice) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // The system keeps the choice and recreates the activity in that language.
            activity.getSystemService(LocaleManager::class.java)?.applicationLocales =
                choice.tag?.let(LocaleList::forLanguageTags) ?: LocaleList.getEmptyLocaleList()
        } else {
            graph.settings.update { it.copy(language = choice) }
            activity.recreate()
        }
    }

    fun setTheme(activity: Activity, graph: AppGraph, choice: ThemeChoice) {
        if (graph.settings.settings.value.theme == choice) return
        graph.settings.update { it.copy(theme = choice) }
        activity.recreate()
    }
}

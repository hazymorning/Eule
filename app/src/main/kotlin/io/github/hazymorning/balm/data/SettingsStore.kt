package io.github.hazymorning.balm.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import java.io.File

/** Light or dark: the system's choice, or the app's own. */
enum class ThemeChoice { SYSTEM, LIGHT, DARK }

/** The app's language: the system's, or one the app has. */
enum class LanguageChoice(val tag: String?) { SYSTEM(null), ENGLISH("en"), GERMAN("de") }

@Serializable
data class Settings(
    /** The examples are created once, after the first login, and never again. */
    val examplesCreated: Boolean = false,
    /** The dashboard's background, so that the window matches it before the page is drawn. */
    val dashboardBackground: Int? = null,
    /** Whether that background is the page's dark look; the other look starts on the app's own surface. */
    val dashboardBackgroundDark: Boolean = false,
    /** The settings were opened from the band at the dashboard's end once; until then a hint tells of it. */
    val settingsFound: Boolean = false,
    val theme: ThemeChoice = ThemeChoice.SYSTEM,
    /** Only before Android 13, which keeps the app's language itself. */
    val language: LanguageChoice = LanguageChoice.SYSTEM,
    /** The family of one of the user's fonts that the dashboard uses, or none for the page's own. */
    val dashboardFont: String? = null,
) {
    fun dashboardBackground(dark: Boolean): Int? = dashboardBackground?.takeIf { dashboardBackgroundDark == dark }
}

class SettingsStore(file: File) {
    private val json = JsonFile(file, Settings.serializer())
    private val state = MutableStateFlow(Settings())

    val settings: StateFlow<Settings> = state.asStateFlow()

    fun load() {
        state.value = json.read() ?: Settings()
    }

    @Synchronized
    fun update(transform: (Settings) -> Settings) {
        val next = transform(state.value)
        if (next == state.value) return
        state.value = next
        json.tryWrite(next)
    }
}

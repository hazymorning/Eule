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
    val theme: ThemeChoice = ThemeChoice.SYSTEM,
    /** Only before Android 13, which keeps the app's language itself. */
    val language: LanguageChoice = LanguageChoice.SYSTEM,
    /** The family of one of the user's fonts that the dashboard uses, or none for the page's own. */
    val dashboardFont: String? = null,
    /**
     * The looks the dashboard's page declared last, by day and at night, so that the screens above it wear the one of
     * the moment from the start, also right after light and dark changed.
     */
    val dashboardLooks: List<DashboardLook> = emptyList(),
) {
    fun dashboardBackground(dark: Boolean): Int? = dashboardBackground?.takeIf { dashboardBackgroundDark == dark }

    fun dashboardLook(dark: Boolean): DashboardLook? = dashboardLooks.firstOrNull { it.dark == dark }

    /**
     * With [look] as what the page declares in its light or [dark] design, or nothing there where it is null; day
     * before night, so that the same look told again changes nothing.
     */
    fun withDashboardLook(look: DashboardLook?, dark: Boolean): Settings {
        val looks = dashboardLooks.filter { it.dark != dark } + listOfNotNull(look?.copy(dark = dark))
        return copy(dashboardLooks = looks.sortedBy { it.dark })
    }
}

/**
 * The colors and corners a dashboard declares for the app's screens above it, such as the settings: its page,
 * the calm surface of what belongs together, a surface that lifts, its ink and its quieter ink as ARGB colors, the
 * corner radius of its cards in CSS pixels, and whether the page showed its dark design then.
 */
@Serializable
data class DashboardLook(
    val page: Int? = null,
    val surface: Int? = null,
    val raised: Int? = null,
    val ink: Int? = null,
    val inkMuted: Int? = null,
    val radius: Float? = null,
    val dark: Boolean = false,
) {
    /** Whether it says enough to color a screen: a page, a surface and an ink. */
    val colored: Boolean get() = page != null && surface != null && ink != null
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

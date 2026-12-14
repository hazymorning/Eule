package io.github.hazymorning.malu.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import java.io.File

enum class ThemeChoice { SYSTEM, LIGHT, DARK }

enum class LanguageChoice(val tag: String?) { SYSTEM(null), ENGLISH("en"), GERMAN("de") }

@Serializable
data class Settings(
    /** How the dashboard starts was chosen, once after the first login; the name stays for the stored settings. */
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
     * The looks the dashboard declared last, light and dark, so that the screens above it match from the start, also
     * right after light and dark changed.
     */
    val dashboardLooks: List<DashboardLook> = emptyList(),
    /** Whether the app asks GitHub for a newer version once at each start. */
    val lookForUpdates: Boolean = true,
) {
    fun dashboardBackground(dark: Boolean): Int? = dashboardBackground?.takeIf { dashboardBackgroundDark == dark }

    fun dashboardLook(dark: Boolean): DashboardLook? = dashboardLooks.firstOrNull { it.dark == dark }

    /** The page's color in light or [dark] as last seen, or else as the page declares it for screens above it. */
    fun dashboardPage(dark: Boolean): Int? = dashboardBackground(dark) ?: dashboardLook(dark)?.page

    /**
     * With [look] as what the page declares in its light or [dark] design, or none for null; light comes first, so
     * that the same look told again changes nothing.
     */
    fun withDashboardLook(look: DashboardLook?, dark: Boolean): Settings {
        val looks = dashboardLooks.filter { it.dark != dark } + listOfNotNull(look?.copy(dark = dark))
        return copy(dashboardLooks = looks.sortedBy { it.dark })
    }
}

/**
 * The colors (ARGB) and card corner radius (CSS pixels) a dashboard declares for the app's screens above it, such as
 * the settings, in its light or [dark] design.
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
        json.writeInBackground { state.value }
    }
}

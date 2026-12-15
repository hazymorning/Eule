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
    /** How the dashboard starts was chosen, once after the first login. */
    val examplesCreated: Boolean = false,
    val dashboardBackground: Int? = null,
    val dashboardBackgroundDark: Boolean = false,
    val theme: ThemeChoice = ThemeChoice.SYSTEM,
    val language: LanguageChoice = LanguageChoice.SYSTEM,
    /** The family of one of the user's fonts that the dashboard uses, or none for the page's own. */
    val dashboardFont: String? = null,
    /** The looks the dashboard declared last, light and dark, so that the screens above it match from the start. */
    val dashboardLooks: List<DashboardLook> = emptyList(),
    /** Whether the app asks GitHub for a newer version once at each start. */
    val lookForUpdates: Boolean = true,
) {
    fun dashboardBackground(dark: Boolean): Int? = dashboardBackground?.takeIf { dashboardBackgroundDark == dark }

    fun dashboardLook(dark: Boolean): DashboardLook? = dashboardLooks.firstOrNull { it.dark == dark }

    fun dashboardPage(dark: Boolean): Int? = dashboardBackground(dark) ?: dashboardLook(dark)?.page

    fun withDashboardLook(look: DashboardLook?, dark: Boolean): Settings {
        val looks = dashboardLooks.filter { it.dark != dark } + listOfNotNull(look?.copy(dark = dark))
        return copy(dashboardLooks = looks.sortedBy { it.dark })
    }
}

/**
 * The colors and card corner radius a dashboard declares for the app's screens above it, such as the settings, in its
 * light or [dark] design.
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

package io.github.hazymorning.balm.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import java.io.File

@Serializable
data class Settings(
    /** The examples are created once, after the first login, and never again. */
    val examplesCreated: Boolean = false,
    /** The dashboard's background, so that the window matches it before the page is drawn. */
    val dashboardBackground: Int? = null,
    /** The settings were opened from the band behind the dashboard once; until then a hint tells of it. */
    val settingsFound: Boolean = false,
)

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

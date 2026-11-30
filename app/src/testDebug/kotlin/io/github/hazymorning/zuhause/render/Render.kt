package io.github.hazymorning.zuhause.render

import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.HomeAssistantClient
import java.io.File

/** One PNG: a screen in a state, fed by an instance, in a theme, at a font scale, on a phone. */
data class Render(
    val screen: RenderScreen,
    val state: String,
    val instance: Instance = Instance.Tidy,
    val theme: Theme = Theme.Light,
    val fontScale: Float = 1f,
    val phone: Phone = Phone.Small,
) {
    val content: @Composable (Home) -> Unit get() = screen.states.getValue(state)

    val qualifiers: String get() = "${phone.size}-${theme.qualifier}-${phone.density}"

    override fun toString(): String =
        listOf(screen.name, state, instance.key, theme.key, fontScale, phone.key).joinToString("-")

    enum class Instance(private val port: Int) {
        Tidy(port = 8123),
        Grown(port = 8124),
        ;

        fun client(): HomeAssistantClient {
            val directory = System.getenv("HOME_ASSISTANT_INSTANCES_DIR") ?: "/tmp/home-assistant-instances"
            val file = File(directory, "$key.access_token")
            check(file.exists()) { "No access token at $file. Build the instance: instances.py reset $key" }
            return HomeAssistantClient(address = "http://127.0.0.1:$port", accessToken = file.readText().trim())
        }
    }

    enum class Theme(val qualifier: String) {
        Light(qualifier = "notnight"),
        Dark(qualifier = "night"),
    }

    // Android Studio's Small Phone and the Pixel 10 Pro XL, from the SDK's device definitions.
    enum class Phone(val size: String, val density: String) {
        Small(size = "w360dp-h640dp", density = "xhdpi"),
        Large(size = "w448dp-h997dp", density = "xxhdpi"),
    }

    companion object {
        /**
         * The renders named by the system properties `render.screen`, `render.state`, `render.instance`,
         * `render.theme`, `render.fontScale` and `render.phone`, each a comma-separated list. A property
         * left out means every value: every screen and state, both instances, themes and phones, and
         * the font scales 1.0 and 2.0.
         */
        fun requested(): List<Render> {
            val screenStates =
                requested("screen", renderScreens) { it.name }
                    .flatMap { screen -> screen.states.keys.map { Render(screen = screen, state = it) } }
            val states = requestedValues("state")
            val unknown = states.orEmpty() - screenStates.map { it.state }.toSet()
            require(unknown.isEmpty()) { "No requested screen has the state ${unknown.joinToString()}" }
            val renders = screenStates.filter { states == null || it.state in states }
            val fontScales = requestedValues("fontScale")?.map(String::toFloat) ?: listOf(1f, 2f)
            return renders
                .asSequence()
                .flatMap { render -> requested("instance", Instance.entries).map { render.copy(instance = it) } }
                .flatMap { render -> requested("theme", Theme.entries).map { render.copy(theme = it) } }
                .flatMap { render -> fontScales.map { render.copy(fontScale = it) } }
                .flatMap { render -> requested("phone", Phone.entries).map { render.copy(phone = it) } }
                .toList()
        }

        private fun requestedValues(property: String): List<String>? =
            System.getProperty("render.$property")?.run { split(',').map(String::trim) }

        private fun <T> requested(property: String, all: List<T>, key: (T) -> String): List<T> {
            val values = requestedValues(property) ?: return all
            val known = all.joinToString(transform = key)
            return values.map { value ->
                all.find { key(it) == value } ?: error("Unknown $property $value. Known: $known")
            }
        }

        private fun <T : Enum<T>> requested(property: String, all: List<T>): List<T> =
            requested(property, all) { it.key }
    }
}

private val Enum<*>.key: String get() = name.lowercase()

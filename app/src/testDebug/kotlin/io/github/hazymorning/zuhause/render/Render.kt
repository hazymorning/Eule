package io.github.hazymorning.zuhause.render

import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.design.theme.Accent
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.liveHome
import io.github.hazymorning.zuhause.haclient.recordedHome

data class Render(
    val specimen: Specimen,
    val state: String,
    val instance: Instance? = Instance.Tidy,
    val theme: Theme = Theme.Light,
    val fontScale: Float = 1f,
    val phone: Phone = Phone.Small,
) {
    val content: @Composable (Home?) -> Unit get() = specimen.states.getValue(state)

    val qualifiers: String
        get() {
            val height = if (specimen.tall) TALL_HEIGHT else phone.height
            val locale = System.getProperty("render.locale")?.let { "$it-" }.orEmpty()
            return "${locale}w${phone.width}dp-h${height}dp-${theme.qualifier}-${phone.density}"
        }

    override fun toString(): String =
        listOfNotNull(specimen.name, state, instance?.key, theme.key, fontScale, phone.key).joinToString("-")

    enum class Instance(private val port: Int) {
        Tidy(port = 8123),
        Grown(port = 8124),
        ;

        // Signs in as the instances' owner (home-assistant-instances/instances.py), reads the home, signs out; with
        // `render.recorded`, reads instead what the tests recorded of the instance, so that no instance needs to run.
        suspend fun home(): Home =
            if (System.getProperty("render.recorded") != null) {
                recordedHome(name.lowercase())
            } else {
                liveHome(address = "http://127.0.0.1:$port", username = "owner", password = "owner-test-password")
            }
    }

    enum class Theme(val qualifier: String) {
        Light(qualifier = "notnight"),
        Dark(qualifier = "night"),
    }

    // Android Studio's Small Phone and the Pixel 10 Pro XL, from the SDK's device definitions.
    enum class Phone(val width: Int, val height: Int, val density: String) {
        Small(width = 360, height = 640, density = "xhdpi"),
        Large(width = 448, height = 997, density = "xxhdpi"),
    }

    companion object {
        /**
         * The renders named by the system properties `render.specimen`, `render.state`, `render.instance`,
         * `render.theme`, `render.fontScale` and `render.phone`, each a comma-separated list. A property
         * left out means every value: every specimen and state, both instances, themes and phones, and
         * the font scales 1.0 and 2.0. A specimen value also names every specimen under it: `catalog`
         * names `catalog.typeRamp` and the rest. A specimen that needs no home renders without an instance.
         * `render.photos` names a directory of area pictures that the palette's catalog entries also show, and
         * `render.covers` one of covers for the players.
         * `render.locale` renders in that language, such as `de`, and `render.accent` in that accent, such as
         * `#94436D` ([accent]).
         */
        fun requested(): List<Render> {
            val specimenStates =
                requestedSpecimens()
                    .flatMap { specimen -> specimen.states.keys.map { Render(specimen = specimen, state = it) } }
            val states = requestedValues("state")
            val unknown = states.orEmpty() - specimenStates.map { it.state }.toSet()
            require(unknown.isEmpty()) { "No requested specimen has the state ${unknown.joinToString()}" }
            val renders = specimenStates.filter { states == null || it.state in states }
            val fontScales = requestedValues("fontScale")?.map(String::toFloat) ?: listOf(1f, 2f)
            return renders
                .asSequence()
                .flatMap { render -> render.instances().map { render.copy(instance = it) } }
                .flatMap { render -> requested("theme", Theme.entries).map { render.copy(theme = it) } }
                .flatMap { render -> fontScales.map { render.copy(fontScale = it) } }
                .flatMap { render -> requested("phone", Phone.entries).map { render.copy(phone = it) } }
                .toList()
        }

        private fun Render.instances(): List<Instance?> =
            if (specimen.needHome) requested("instance", Instance.entries) else listOf(null)

        private fun requestedSpecimens(): List<Specimen> {
            val values = requestedValues("specimen") ?: return specimens
            val known = specimens.joinToString { it.name }
            return values.flatMap { value ->
                specimens
                    .filter { it.name == value || it.name.startsWith("$value.") }
                    .ifEmpty { error("Unknown specimen $value. Known: $known") }
            }
        }

        /** The accent `render.accent` names by its key, Neutral or a hex code, else the default. */
        val accent: Accent
            get() = Accent.fromKey(System.getProperty("render.accent"))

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

// Tall enough for the longest catalog page at font scale 2; the image is cut to the page.
private const val TALL_HEIGHT = 4000

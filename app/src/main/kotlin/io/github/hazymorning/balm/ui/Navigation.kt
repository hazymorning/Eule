package io.github.hazymorning.balm.ui

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import io.github.hazymorning.balm.data.BlockKind

/** The screens above the dashboard and the login; kept as text so they survive process death. */
sealed interface Route {
    data object Settings : Route
    data object Appearance : Route
    data object Backup : Route
    data object Templates : Route
    data class Blocks(val kind: BlockKind) : Route
    data class Editor(val id: String) : Route
    /** The card picker; the new card goes right after the module [after], or else at the end. */
    data class AddCard(val after: String? = null) : Route
    data object Connection : Route
    data object Fonts : Route
    /** The login page at [url]; without one, the signed-in server's, at whichever of its addresses answers. */
    data class Login(val url: String? = null) : Route

    fun encode(): String = when (this) {
        Settings -> "settings"
        Appearance -> "appearance"
        Backup -> "backup"
        Templates -> "templates"
        is Blocks -> "blocks:${kind.name}"
        is Editor -> "editor:$id"
        is AddCard -> "add:${after.orEmpty()}"
        Connection -> "connection"
        Fonts -> "fonts"
        is Login -> "login:${url.orEmpty()}"
    }

    companion object {
        fun decode(text: String): Route? {
            val name = text.substringBefore(':')
            val argument = text.substringAfter(':', "")
            return when (name) {
                "settings" -> Settings
                "appearance" -> Appearance
                "backup" -> Backup
                "templates" -> Templates
                "blocks" -> BlockKind.entries.firstOrNull { it.name == argument }?.let(::Blocks)
                "editor" -> Editor(argument)
                "add" -> AddCard(argument.ifEmpty { null })
                "connection" -> Connection
                "fonts" -> Fonts
                "login" -> Login(argument.ifEmpty { null })
                else -> null
            }
        }
    }
}

val RouteStackSaver = Saver<SnapshotStateList<Route>, List<String>>(
    save = { stack -> stack.map(Route::encode) },
    restore = { saved -> saved.mapNotNull(Route::decode).toMutableStateList() },
)

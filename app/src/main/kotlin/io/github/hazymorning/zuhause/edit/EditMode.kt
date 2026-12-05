package io.github.hazymorning.zuhause.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Edit mode, one for the whole app: Settings turns it on, and Done on its bar, Back on a tab or a tap on Settings
 * turns it off. While it is on, every page stays the page it is, but nothing on it switches: what it shows is moved,
 * changed, added and taken off instead. Every edit applies at once; nothing waits for Done.
 */
class EditMode(isOn: Boolean = false) {
    var isOn: Boolean by mutableStateOf(isOn)
        private set

    fun enter() {
        isOn = true
    }

    fun leave() {
        isOn = false
    }
}

/** Where the screens and the edit sheets read edit mode; outside the app's screens, such as in a render, it is off. */
val LocalEditMode = staticCompositionLocalOf { EditMode() }

/** Edit mode kept across a rotation and a process restart. */
@Composable
fun rememberEditMode(): EditMode = rememberSaveable(saver = editModeSaver) { EditMode() }

private val editModeSaver = Saver<EditMode, Boolean>(save = { it.isOn }, restore = ::EditMode)

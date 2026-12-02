package io.github.hazymorning.zuhause.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Edit mode, one for the whole app: a long press on Home or in a room turns it on, Done turns it off. Every edit
 * applies at once; nothing waits for Done.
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

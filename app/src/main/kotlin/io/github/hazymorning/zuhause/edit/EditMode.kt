package io.github.hazymorning.zuhause.edit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.hazymorning.zuhause.layout.LayoutChangeRecord

/**
 * Edit mode, one for the whole app: Settings turns it on, and Done at the foot of the screen turns it off. While it is
 * on, every page stays the page it is, but nothing on it switches: what it shows is moved, changed, added and taken off
 * instead. Every edit shows at once, as it will stay, but only Done keeps it: Back on a tab, or a tap on Settings or
 * search, where edit mode ends, first asks whether to keep what changed or bring back what was when it began. The app
 * keeps it while it runs, so that screens made anew, as on a change of the system's dark theme, find it as it was.
 */
class EditMode {
    var isOn: Boolean by mutableStateOf(false)
        private set

    // The changes as they were when edit mode began, which leaving without keeping what changed brings back.
    private var start: LayoutChangeRecord? = null

    /** The tab chosen while edit mode asked whether to keep what changed, which the app goes to once it has ended. */
    var next: String? by mutableStateOf(null)

    /** Begins edit mode on the changes as they are ([record]). */
    fun enter(record: LayoutChangeRecord) {
        start = record
        isOn = true
    }

    /** Whether anything changed since edit mode began, against the changes as they are ([record]). */
    fun hasChanged(record: LayoutChangeRecord): Boolean =
        start?.let { it.changes != record.changes || it.tabs != record.tabs } == true

    /** Ends edit mode; what it began with, for what changed in it to be taken back, or null where it was off. */
    fun leave(): LayoutChangeRecord? {
        val began = start
        start = null
        isOn = false
        return began
    }
}

/** Where the screens and the edit sheets read edit mode; outside the app's screens, such as in a render, it is off. */
val LocalEditMode = staticCompositionLocalOf { EditMode() }

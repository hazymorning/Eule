package io.github.hazymorning.zuhause.update

sealed interface UpdatePhase {
    /** Also before the first check, and when there is no release. */
    data object UpToDate : UpdatePhase

    /** A check asked for in Settings is under way. */
    data object Checking : UpdatePhase

    /** A newer version on a metered network: it waits for the "Download" tap. */
    data class Available(val versionName: String, val size: Long) : UpdatePhase

    data class Downloading(val versionName: String, val size: Long, val fraction: Float) : UpdatePhase

    /** A verified update file waits to be installed; [isNoticeDue] until Settings has shown it. */
    data class Ready(val versionName: String, val path: InstallPath, val isNoticeDue: Boolean) : UpdatePhase

    /** The ready update has gone to Android's installer. */
    data class Installing(val versionName: String) : UpdatePhase

    /** This process is the new version. */
    data class Installed(val versionName: String) : UpdatePhase

    data class Failed(val error: UpdateError) : UpdatePhase
}

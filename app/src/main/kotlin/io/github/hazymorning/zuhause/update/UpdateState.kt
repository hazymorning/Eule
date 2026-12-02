package io.github.hazymorning.zuhause.update

/** Where the update stands, beside the own [version] (its versionName) that Settings shows. */
data class UpdateState(val version: String, val phase: UpdatePhase)

internal fun UpdateState.ready(versionName: String, path: InstallPath): UpdateState =
    copy(phase = UpdatePhase.Ready(versionName, path, isNoticeDue = path != InstallPath.Silent))

/** A ready update with its install path read again: a change to a path that needs the user makes the notice due. */
internal fun UpdateState.withPath(path: InstallPath): UpdateState {
    val ready = phase as? UpdatePhase.Ready
    return if (ready == null || ready.path == path) this else ready(ready.versionName, path)
}

internal fun UpdateState.withNotice(isDue: Boolean): UpdateState {
    val ready = phase as? UpdatePhase.Ready ?: return this
    return copy(phase = ready.copy(isNoticeDue = isDue))
}

/** A check that could not reach the update address keeps a ready update and the news of an installed one. */
internal fun UpdateState.failed(error: UpdateError): UpdateState {
    val isKept = error == UpdateError.Unreachable && (phase is UpdatePhase.Ready || phase is UpdatePhase.Installed)
    return if (isKept) this else copy(phase = UpdatePhase.Failed(error))
}

/** A check shows itself only where nothing more telling stands: a ready, installing or installed update stays. */
internal fun UpdateState.checking(): UpdateState =
    if (phase == UpdatePhase.UpToDate || phase is UpdatePhase.Failed) copy(phase = UpdatePhase.Checking) else this

internal fun UpdateState.installing(): UpdateState {
    val ready = phase as? UpdatePhase.Ready ?: return this
    return copy(phase = UpdatePhase.Installing(ready.versionName))
}

/** The installer answered without installing: the update is ready again on [path]. */
internal fun UpdateState.installEnded(path: InstallPath): UpdateState {
    val installing = phase as? UpdatePhase.Installing ?: return this
    return ready(installing.versionName, path)
}

/** Nothing newer than this version: an installed update stays news for the life of the process. */
internal fun UpdateState.upToDate(): UpdateState =
    if (phase is UpdatePhase.Installed) this else copy(phase = UpdatePhase.UpToDate)

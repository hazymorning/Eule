package io.github.hazymorning.zuhause.home

import io.github.hazymorning.zuhause.update.InstallPath
import io.github.hazymorning.zuhause.update.UpdatePhase
import io.github.hazymorning.zuhause.update.UpdateState

/**
 * The version the update notice on Home names (screens 9.1, update decision S8): a ready update that needs the user
 * and that Settings has not shown this process; null otherwise. A silent update says nothing on Home.
 */
fun updateNotice(update: UpdateState): String? {
    val ready = update.phase as? UpdatePhase.Ready ?: return null
    return ready.versionName.takeIf { ready.isNoticeDue && ready.path != InstallPath.Silent }
}

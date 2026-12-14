package io.github.hazymorning.malu.data

import android.app.NotificationManager
import android.app.job.JobScheduler
import android.content.Context
import android.content.pm.ShortcutManager
import io.github.hazymorning.malu.FormerName
import java.io.File
import java.security.KeyStore

/**
 * This app installs as an update over an older, unrelated app with the same ID. Whatever that app left behind is
 * removed once, before anything reads a file or starts a WebView; only the [OWN] directories stay, which a backup of
 * this app may have restored.
 */
object LegacyData {
    const val OWN = "malu"
    private val SYSTEM = setOf("lib", "code_cache")

    fun removeOnce(context: Context) {
        // To what follows, the folders of an install from before the rename would look left behind.
        FormerName.moveIn(context)
        val marker = File(File(context.noBackupFilesDir, OWN), ".legacy-removed")
        if (marker.exists()) return
        clear(context.dataDir)
        clear(context.createDeviceProtectedStorageContext().dataDir)
        (context.externalCacheDirs + context.getExternalFilesDirs(null)).filterNotNull().forEach { dir ->
            dir.listFiles()?.forEach { it.deleteRecursively() }
        }
        bestEffort {
            val keys = KeyStore.getInstance(TokenStore.KEYSTORE).apply { load(null) }
            keys.aliases().toList().filter { it != TokenStore.ALIAS }.forEach(keys::deleteEntry)
        }
        bestEffort {
            val notifications = context.getSystemService(NotificationManager::class.java)
            notifications.notificationChannels.forEach { notifications.deleteNotificationChannel(it.id) }
            notifications.notificationChannelGroups.forEach { notifications.deleteNotificationChannelGroup(it.id) }
        }
        bestEffort {
            val shortcuts = context.getSystemService(ShortcutManager::class.java)
            shortcuts.removeAllDynamicShortcuts()
            shortcuts.disableShortcuts(shortcuts.pinnedShortcuts.map { it.id })
        }
        bestEffort { context.getSystemService(JobScheduler::class.java).cancelAll() }
        marker.parentFile?.mkdirs()
        marker.createNewFile()
    }

    // Each step stands alone: one that fails must not keep the app from starting.
    private inline fun bestEffort(step: () -> Unit) {
        try {
            step()
        } catch (e: Exception) {
            return
        }
    }

    private fun clear(dataDir: File?) {
        dataDir?.listFiles()?.forEach { entry ->
            when (entry.name) {
                in SYSTEM -> Unit
                "files", "no_backup" -> entry.listFiles()?.filter { it.name != OWN }?.forEach { it.deleteRecursively() }
                else -> entry.deleteRecursively()
            }
        }
    }
}

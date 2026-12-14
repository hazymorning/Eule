package io.github.hazymorning.malu.appupdate

import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import androidx.core.content.IntentCompat
import io.github.hazymorning.malu.graph

class UpdateResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val version = intent.getStringExtra(VERSION) ?: return
        val app = context.applicationContext
        val updates = context.graph.updates
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirm = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java) ?: return
                // Started from here, an intent acts for this app: it may open Android's installer, but none of the app's
                // own screens, and it grants no access to the app's files.
                if (aimsAt(confirm, app.packageName)) {
                    updates.notInstalled(version)
                    return
                }
                confirm.removeFlags(URI_GRANTS)
                updates.confirm(version) {
                    try {
                        app.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        true
                    } catch (_: ActivityNotFoundException) {
                        false
                    }
                }
            }

            // Success ends this process; aborted means the user declined.
            PackageInstaller.STATUS_SUCCESS, PackageInstaller.STATUS_FAILURE_ABORTED -> Unit

            else -> updates.notInstalled(version)
        }
    }

    companion object {
        private const val VERSION = "version"

        private const val URI_GRANTS = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
            Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or Intent.FLAG_GRANT_PREFIX_URI_PERMISSION

        /** Whether [intent] names the package [own], itself or through the selector that would decide where it goes. */
        private fun aimsAt(intent: Intent, own: String): Boolean =
            listOfNotNull(intent, intent.selector).any { it.component?.packageName == own || it.`package` == own }

        fun pending(context: Context, session: Int, version: String): PendingIntent = PendingIntent.getBroadcast(
            context,
            session,
            Intent(context, UpdateResultReceiver::class.java).putExtra(VERSION, version),
            // Mutable: the installer adds the status and confirmation intent.
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
        )
    }
}

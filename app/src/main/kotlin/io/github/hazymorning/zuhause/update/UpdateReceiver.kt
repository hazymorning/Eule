package io.github.hazymorning.zuhause.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.hazymorning.zuhause.App

/** Hands the status of an install session to [Update]; not exported, so only the platform's sender reaches it. */
internal class UpdateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Kept alive until handled: the status can wake a process that must first read its update directory.
        val pending = goAsync()
        (context.applicationContext as App).update.receive(intent).invokeOnCompletion { pending.finish() }
    }
}

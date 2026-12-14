package io.github.hazymorning.malu

import android.app.Activity
import android.content.Intent
import android.os.Bundle

/**
 * The launcher's shortcut to Settings. Android starts a shortcut in a cleared task; this one passes it on to the app's
 * task, which keeps its dashboard and stays the app's own in Recents and for Back.
 */
class SettingsShortcut : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startActivity(
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setClass(this, MainActivity::class.java)
                .putExtra(MainActivity.OPEN_SETTINGS, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        )
        finish()
    }
}

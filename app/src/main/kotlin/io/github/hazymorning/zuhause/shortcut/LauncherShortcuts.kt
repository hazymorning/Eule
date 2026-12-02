package io.github.hazymorning.zuhause.shortcut

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import androidx.core.content.edit
import io.github.hazymorning.zuhause.MainActivity
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.ShortcutMenu
import java.util.Locale
import java.util.UUID

/**
 * The app's shortcuts on the launcher, set from the home's [Shortcut]s. Each opens the app, which runs it once the home
 * is live. Each carries a token that only this install knows, since any app may open the app with any extras: an
 * intent without it runs nothing.
 */
class LauncherShortcuts(private val context: Context) {
    private val manager = context.getSystemService(ShortcutManager::class.java)
    private val stored = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    private val token: String by lazy { stored.getString(TOKEN, null) ?: newToken() }
    private var shown: Pair<List<Shortcut>, Locale>? = null

    /** Offers [shortcuts], in that order, with labels in [locale]; none while there are none. */
    fun show(shortcuts: List<Shortcut>, locale: Locale) {
        if (shown == shortcuts to locale) return
        shown = shortcuts to locale
        manager.dynamicShortcuts = shortcuts.mapIndexed { rank, shortcut -> info(shortcut, rank) }
    }

    /** The id of the shortcut that [intent] opened the app with, or null when it was not one of these. */
    fun tapped(intent: Intent): String? =
        intent
            .takeIf { it.action == ACTION && it.getStringExtra(EXTRA_TOKEN) == token }
            ?.getStringExtra(EXTRA_SHORTCUT)

    /** Tells the launcher that the shortcut [id] was used, so it can rank it. */
    fun reportUsed(id: String) {
        manager.reportShortcutUsed(id)
    }

    private fun info(shortcut: Shortcut, rank: Int): ShortcutInfo {
        val (label, longLabel, glyph) =
            when (shortcut) {
                Shortcut.LightsOff -> {
                    Triple(
                        first = context.getString(R.string.shortcut_lights_off),
                        second = context.getString(R.string.shortcut_lights_off_long),
                        third = Glyph.Lights,
                    )
                }

                is Shortcut.Run -> {
                    Triple(first = shortcut.name, second = shortcut.name, third = shortcut.glyph)
                }
            }
        val intent =
            Intent(ACTION, null, context, MainActivity::class.java)
                .putExtra(EXTRA_SHORTCUT, shortcut.id)
                .putExtra(EXTRA_TOKEN, token)
        return ShortcutInfo
            .Builder(context, shortcut.id)
            .setShortLabel(label)
            .setLongLabel(longLabel)
            .setIcon(ShortcutMenu.icon(context, glyph))
            .setIntent(intent)
            .setRank(rank)
            .build()
    }

    // A random UUID: 122 bits from a SecureRandom.
    private fun newToken(): String {
        val created = UUID.randomUUID().toString()
        stored.edit { putString(TOKEN, created) }
        return created
    }

    private companion object {
        const val ACTION = "io.github.hazymorning.zuhause.action.SHORTCUT"
        const val EXTRA_SHORTCUT = "shortcut"
        const val EXTRA_TOKEN = "token"
        const val FILE = "shortcuts"
        const val TOKEN = "token"
    }
}

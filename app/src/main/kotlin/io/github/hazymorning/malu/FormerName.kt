package io.github.hazymorning.malu

import android.content.Context
import io.github.hazymorning.malu.data.Block
import io.github.hazymorning.malu.data.JsonFile
import io.github.hazymorning.malu.data.LegacyData
import io.github.hazymorning.malu.data.Server
import io.github.hazymorning.malu.data.ServerStore
import io.github.hazymorning.malu.data.TokenStore
import java.io.File
import java.io.IOException
import java.security.KeyStore

/**
 * The name the app had before Malu, and how what it kept under that name moves over: the files of an install, the
 * login, the storage of the dashboard's page, and the names dashboards and backups use for the app's styles, events and
 * paths. This is the only place the former name appears.
 */
object FormerName {
    internal const val NAME = "balm"
    private val TITLE = NAME.replaceFirstChar(Char::uppercaseChar)

    private const val FOLDER = "${NAME}2"
    private const val KEY_ALIAS = "$FOLDER.login"

    /** The client a login made before the rename belongs to; Home Assistant renews it only for that client. */
    const val CLIENT_ID = "https://$NAME.localhost/"

    /** The dashboard's address before the rename, whose storage holds favourites and the like. */
    const val ORIGIN = "https://$NAME.localhost"

    const val BACKUP_FORMAT = "$NAME-backup"

    private const val LOGIN_PENDING = ".login-pending"
    private const val STORAGE_PENDING = ".storage-pending"
    private const val HOMES_FORGOTTEN = ".homes-forgotten"

    private val CODE = Regex("""(?<![\w$])$NAME(?=[-.A-Z])|(?<=/_)$NAME(?=/)|(?<=\.)$NAME(?![\w$])""")
    private val WORD = Regex("""\b$TITLE(?=s?\b)""")

    /**
     * Moves the files of an install from before the rename where the app keeps them now, and forgets the home networks
     * the app once took by itself.
     */
    fun moveIn(context: Context) {
        val oldShared = File(context.filesDir, FOLDER)
        val oldLocal = File(context.noBackupFilesDir, FOLDER)
        if (oldShared.exists() || oldLocal.exists()) {
            oldLocal.mkdirs()
            File(oldLocal, LOGIN_PENDING).createNewFile()
            File(oldLocal, STORAGE_PENDING).createNewFile()
        }
        val local = File(context.noBackupFilesDir, LegacyData.OWN)
        move(oldShared, File(context.filesDir, LegacyData.OWN))
        move(oldLocal, local)
        for (cache in listOf("$FOLDER-http", "$FOLDER-share")) File(context.cacheDir, cache).deleteRecursively()
        val login = File(local, LOGIN_PENDING)
        if (login.exists() && carryLogin(File(local, TokenStore.FILE))) login.delete()
        val server = JsonFile(File(local, ServerStore.FILE), Server.serializer())
        forgetHomesOnce(local, server::read, server::tryWrite)
    }

    /**
     * [server] without its home networks. Older releases also took a network for home by themselves, wherever a local
     * address answered like the server, and any network can answer like it; the user confirms home again, once.
     */
    internal fun withoutHomes(server: Server): Server =
        if (server.homeNetworks.isEmpty()) server else server.copy(homeNetworks = emptyList())

    /** Forgets the server's home networks once on each install; homes confirmed after this stay. */
    internal fun forgetHomesOnce(local: File, read: () -> Server?, write: (Server) -> Boolean) {
        val done = File(local, HOMES_FORGOTTEN)
        if (done.exists()) return
        val server = read()
        val forgotten = server?.let(::withoutHomes)
        if (forgotten != null && forgotten !== server && !write(forgotten)) return
        try {
            local.mkdirs()
            done.createNewFile()
        } catch (e: IOException) {
        }
    }

    fun storagePending(context: Context): Boolean = pendingMark(context).exists()

    fun storageMoved(context: Context) {
        pendingMark(context).delete()
    }

    private fun pendingMark(context: Context) = File(File(context.noBackupFilesDir, LegacyData.OWN), STORAGE_PENDING)

    fun rename(text: String): String {
        if (!text.contains(NAME, ignoreCase = true)) return text
        return text.replace(CODE, "malu").replace(WORD, "Malu")
    }

    fun rename(block: Block): Block {
        val content = rename(block.content)
        val name = rename(block.name)
        return if (content == block.content && name == block.name) block else block.copy(name = name, content = content)
    }

    private fun move(from: File, to: File) {
        if (!from.exists()) return
        if (!to.exists() && from.renameTo(to)) return
        to.mkdirs()
        from.listFiles()?.forEach { child ->
            val target = File(to, child.name)
            if (!target.exists() && !child.renameTo(target)) child.copyRecursively(target)
        }
        from.deleteRecursively()
    }

    private fun carryLogin(file: File): Boolean = try {
        val keys = KeyStore.getInstance(TokenStore.KEYSTORE).apply { load(null) }
        if (keys.containsAlias(KEY_ALIAS)) {
            val tokens = TokenStore(file, KEY_ALIAS).load()
            when {
                tokens != null -> TokenStore(file).save(tokens.copy(clientId = CLIENT_ID))
                TokenStore(file).load() == null -> file.delete()
            }
            keys.deleteEntry(KEY_ALIAS)
        }
        true
    } catch (e: Exception) {
        false
    }
}

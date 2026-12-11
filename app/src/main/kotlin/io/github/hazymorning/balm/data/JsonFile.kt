package io.github.hazymorning.balm.data

import android.util.AtomicFile
import io.github.hazymorning.balm.ha.HaJson
import kotlinx.serialization.KSerializer
import java.io.File

/** A JSON document on disk that is replaced atomically, so a crash mid-write never leaves half a file. */
class JsonFile<T>(file: File, private val serializer: KSerializer<T>) {
    private val atomic = AtomicFile(file.also { it.parentFile?.mkdirs() })

    /** The stored value, or null when there is none or it cannot be read. */
    fun read(): T? = try {
        atomic.readFully().decodeToString().let { HaJson.decodeFromString(serializer, it) }
    } catch (e: Exception) {
        null
    }

    /** Like [write], but a full or broken storage only costs this one write; the value stays in memory. */
    fun tryWrite(value: T): Boolean = try {
        write(value)
        true
    } catch (e: java.io.IOException) {
        false
    }

    @Synchronized
    private fun write(value: T) {
        val stream = atomic.startWrite()
        try {
            stream.write(HaJson.encodeToString(serializer, value).encodeToByteArray())
            atomic.finishWrite(stream)
        } catch (e: Exception) {
            atomic.failWrite(stream)
            throw e
        }
    }

    fun exists(): Boolean = atomic.baseFile.exists()

    /** Moves an unreadable file aside, so that it is kept for the user but no longer read. */
    fun setAside(name: String) {
        val base = atomic.baseFile
        base.renameTo(java.io.File(base.parentFile, name))
    }

    fun delete() = atomic.delete()
}

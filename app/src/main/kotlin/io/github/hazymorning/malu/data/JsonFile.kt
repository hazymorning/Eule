package io.github.hazymorning.malu.data

import android.util.AtomicFile
import io.github.hazymorning.malu.ha.HaJson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.serialization.KSerializer
import java.io.File
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean

/** A JSON document on disk that is replaced atomically, so a crash mid-write never leaves half a file. */
class JsonFile<T>(file: File, private val serializer: KSerializer<T>) {
    private val atomic = AtomicFile(file.also { it.parentFile?.mkdirs() })
    private val background = Coalesced(CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1)))

    /** The stored value, or null when there is none or it cannot be read. */
    fun read(): T? = try {
        atomic.readFully().decodeToString().let { HaJson.decodeFromString(serializer, it) }
    } catch (e: Exception) {
        null
    }

    /** Like [write], but a full or broken storage only costs this one write. */
    fun tryWrite(value: T): Boolean = try {
        write(value)
        true
    } catch (e: IOException) {
        false
    }

    /**
     * Writes what [latest] gives when its turn comes, or deletes the file for null, away from the caller's thread so
     * that a slow disk never holds it up; writes take turns, so the latest value is the one that stays. A write that
     * still waits for its turn also serves the calls that come meanwhile, so that many changes in a row, however fast,
     * end in one write instead of a queue the disk never works off.
     */
    fun writeInBackground(latest: () -> T?) {
        background.launch {
            val value = latest()
            if (value == null) delete() else tryWrite(value)
        }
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
        base.renameTo(File(base.parentFile, name))
    }

    fun delete() = atomic.delete()
}

/**
 * Runs jobs on [scope], but only one at a time waits for its turn: a job launched while another still waits is left
 * out, as the waiting one reads what is newest once it runs. One launched while another runs gets a turn of its own.
 */
internal class Coalesced(private val scope: CoroutineScope) {
    private val waiting = AtomicBoolean(false)

    fun launch(job: () -> Unit) {
        if (!waiting.compareAndSet(false, true)) return
        scope.launch {
            waiting.set(false)
            job()
        }
    }
}

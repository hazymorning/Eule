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

class JsonFile<T>(file: File, private val serializer: KSerializer<T>) {
    private val atomic = AtomicFile(file.also { it.parentFile?.mkdirs() })
    private val background = Coalesced(CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1)))

    fun read(): T? = try {
        atomic.readFully().decodeToString().let { HaJson.decodeFromString(serializer, it) }
    } catch (e: Exception) {
        null
    }

    fun tryWrite(value: T): Boolean = try {
        write(value)
        true
    } catch (e: IOException) {
        false
    }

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

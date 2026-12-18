package io.github.hazymorning.malu.data

import androidx.core.util.AtomicFile
import io.github.hazymorning.malu.ha.HaJson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.KSerializer
import java.io.File
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean

class JsonFile<T>(file: File, private val serializer: KSerializer<T>) {
    private val atomic = AtomicFile(file)

    /** The stored value; null when there is none or it cannot be read. */
    fun read(): T? = try {
        HaJson.decodeFromString(serializer, atomic.readFully().decodeToString())
    } catch (e: Exception) {
        null
    }

    fun tryWrite(value: T): Boolean = try {
        write(value)
        true
    } catch (e: IOException) {
        false
    }

    /** Writes what [latest] gives, or deletes the file for null; asked under the lock, so the last writer wins. */
    @Synchronized
    fun writeLatest(latest: () -> T?) {
        val value = latest()
        if (value == null) delete() else tryWrite(value)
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

    @Synchronized
    fun delete() = atomic.delete()
}

/** Runs a job in [scope] after a delay; calls that come before it starts share that run. */
internal class Coalesced(private val scope: CoroutineScope) {
    private val waiting = AtomicBoolean(false)

    fun launch(delayMillis: Long = 0, job: () -> Unit) {
        if (!waiting.compareAndSet(false, true)) return
        scope.launch {
            delay(delayMillis)
            waiting.set(false)
            job()
        }
    }
}

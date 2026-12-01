package io.github.hazymorning.zuhause

import android.util.AtomicFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException

/** One stored value in one file, written whole or not at all. An unreadable file is set aside and read as missing. */
@Suppress("InjectDispatcher") // File I/O belongs on the IO dispatcher wherever a store is called from.
class Store<T : Any>(
    private val file: File,
    private val encode: (T) -> ByteArray,
    private val decode: (ByteArray) -> T?,
) {
    private val atomicFile = AtomicFile(file)
    private val lock = Mutex()

    /** A store of JSON. */
    constructor(file: File, serializer: KSerializer<T>) : this(
        file = file,
        encode = { storeJson.encodeToString(serializer, it).encodeToByteArray() },
        decode = { bytes -> storeJson.decodeOrNull(serializer, bytes) },
    )

    /** The stored value; null when the file is missing or unreadable. */
    suspend fun read(): T? =
        lock.withLock {
            withContext(Dispatchers.IO) {
                readOrNull()
            }
        }

    /** Replaces the stored value; on failure the previous one stays. */
    suspend fun write(value: T) {
        lock.withLock {
            withContext(Dispatchers.IO) {
                writeFully(encode(value))
            }
        }
    }

    suspend fun delete() {
        lock.withLock { withContext(Dispatchers.IO) { atomicFile.delete() } }
    }

    private fun readOrNull(): T? {
        val bytes =
            try {
                atomicFile.readFully()
            } catch (_: FileNotFoundException) {
                return null
            } catch (_: IOException) {
                null
            }
        val value = bytes?.let(decode)
        if (value == null) setAside()
        return value
    }

    private fun writeFully(bytes: ByteArray) {
        val stream =
            try {
                atomicFile.startWrite()
            } catch (_: IOException) {
                return
            }
        try {
            stream.write(bytes)
            atomicFile.finishWrite(stream)
        } catch (_: IOException) {
            atomicFile.failWrite(stream)
        }
    }

    // Kept beside the file under a name no store reads, never overwritten.
    private fun setAside() {
        val name = "${file.nameWithoutExtension}.unreadable-${System.currentTimeMillis()}.json"
        file.renameTo(File(file.parentFile, name))
    }
}

private val storeJson =
    Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        allowStructuredMapKeys = true
    }

private fun <T> Json.decodeOrNull(serializer: KSerializer<T>, bytes: ByteArray): T? =
    try {
        decodeFromString(serializer, bytes.decodeToString())
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

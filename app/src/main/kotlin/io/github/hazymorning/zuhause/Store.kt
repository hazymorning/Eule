package io.github.hazymorning.zuhause

import android.util.AtomicFile
import io.github.hazymorning.zuhause.feature.Stored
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

/**
 * One stored value in one file, written whole or not at all. An unreadable file is set aside and read as missing; an
 * encrypted one is not set aside, because unreadable means signed out there, and one that cannot be read now throws.
 */
@Suppress("InjectDispatcher") // File I/O belongs on the IO dispatcher wherever a store is called from.
class Store<T : Any>(
    private val file: File,
    private val encode: (T) -> ByteArray,
    private val decode: (ByteArray) -> T?,
    private val encryption: Encryption? = null,
) : Stored<T> {
    private val atomicFile = AtomicFile(file)
    private val lock = Mutex()

    /** A store of JSON; a value that [isCurrent] refuses, such as one of another version, counts as unreadable. */
    constructor(file: File, serializer: KSerializer<T>, isCurrent: (T) -> Boolean = { true }) : this(
        file = file,
        encode = { storeJson.encodeToString(serializer, it).encodeToByteArray() },
        decode = { bytes -> storeJson.decodeOrNull(serializer, bytes)?.takeIf(isCurrent) },
    )

    fun exists(): Boolean = atomicFile.baseFile.exists()

    /**
     * The stored value; null when the file is missing or unreadable. An encrypted file that may be readable at the
     * next attempt, after a read error or a Keystore failure, throws an [IOException].
     */
    override suspend fun read(): T? =
        lock.withLock {
            withContext(Dispatchers.IO) {
                readOrNull()
            }
        }

    /** Replaces the stored value and says whether it did; on failure the previous one stays. */
    override suspend fun write(value: T): Boolean =
        lock.withLock {
            withContext(Dispatchers.IO) {
                val plain = encode(value)
                val bytes = if (encryption == null) plain else encryption.seal(plain)
                bytes != null && writeFully(bytes)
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
            } catch (failure: IOException) {
                if (encryption != null) throw failure
                null
            }
        val plain = if (encryption == null) bytes else bytes?.let(encryption::open)
        val value = plain?.let(decode)
        if (value == null && encryption == null) setAside()
        return value
    }

    private fun writeFully(bytes: ByteArray): Boolean {
        val stream =
            try {
                atomicFile.startWrite()
            } catch (_: IOException) {
                return false
            }
        return try {
            stream.write(bytes)
            atomicFile.finishWrite(stream)
            true
        } catch (_: IOException) {
            atomicFile.failWrite(stream)
            false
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

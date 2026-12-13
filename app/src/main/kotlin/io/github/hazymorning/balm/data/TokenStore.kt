package io.github.hazymorning.balm.data

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import io.github.hazymorning.balm.ha.HaJson
import io.github.hazymorning.balm.ha.Tokens
import kotlinx.serialization.Serializable
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * The login, encrypted with a key that never leaves the Android Keystore. The file lives in the no-backup
 * directory, and even a copy of it is useless without this device's key.
 */
class TokenStore(file: File) {
    private val atomic = AtomicFile(file.also { it.parentFile?.mkdirs() })
    private var cached: Tokens? = null
    private var loaded = false

    /** Whether a login is stored, without decrypting it. */
    @Synchronized
    fun exists(): Boolean = cached != null || (!loaded && atomic.baseFile.exists())

    @Synchronized
    fun load(): Tokens? {
        if (loaded) return cached
        cached = try {
            val bytes = atomic.readFully()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, bytes, 0, IV_SIZE))
            val plain = cipher.doFinal(bytes, IV_SIZE, bytes.size - IV_SIZE).decodeToString()
            HaJson.decodeFromString(Stored.serializer(), plain).let { Tokens(it.access, it.refresh, it.expires) }
        } catch (e: Exception) {
            null
        }
        loaded = true
        return cached
    }

    @Synchronized
    fun save(tokens: Tokens) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val plain = HaJson.encodeToString(Stored.serializer(), Stored(tokens.accessToken, tokens.refreshToken, tokens.expiresAt))
        val sealed = cipher.iv + cipher.doFinal(plain.encodeToByteArray())
        val stream = atomic.startWrite()
        try {
            stream.write(sealed)
            atomic.finishWrite(stream)
        } catch (e: Exception) {
            atomic.failWrite(stream)
            throw e
        }
        cached = tokens
        loaded = true
    }

    @Synchronized
    fun clear() {
        atomic.delete()
        cached = null
        loaded = true
    }

    private fun key(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (keyStore.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE).apply {
            init(
                KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build(),
            )
        }.generateKey()
    }

    @Serializable
    private data class Stored(val access: String, val refresh: String, val expires: Long)

    companion object {
        const val KEYSTORE = "AndroidKeyStore"
        const val ALIAS = "balm2.login"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val IV_SIZE = 12
    }
}

package io.github.hazymorning.zuhause

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.InvalidAlgorithmParameterException
import java.security.KeyStore
import java.security.ProviderException
import java.security.UnrecoverableKeyException
import java.util.Base64
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Seals the sign-in files with an AES-GCM key that never leaves the Android Keystore (sign-in decision S6). Call it
 * off the main thread: the Keystore is slow.
 */
class Encryption {
    /** The envelope `{"version":1,"iv":…,"ciphertext":…}` around [bytes]; null when the Keystore fails. */
    fun seal(bytes: ByteArray): ByteArray? =
        keystoreOrNull {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, existingKey() ?: newKey())
            val ciphertext = cipher.doFinal(bytes)
            val envelope =
                buildJsonObject {
                    put(key = VERSION, value = ENVELOPE_VERSION)
                    put(key = IV, value = Base64.getEncoder().encodeToString(cipher.iv))
                    put(key = CIPHERTEXT, value = Base64.getEncoder().encodeToString(ciphertext))
                }
            envelope.toString().encodeToByteArray()
        }

    /**
     * What [seal] sealed; null for anything else: another version, another key, a missing key, tampered bytes. Any
     * other Keystore failure may pass, such as a busy Keystore, and is thrown as an [IOException].
     */
    fun open(bytes: ByteArray): ByteArray? =
        openedOrNull {
            val envelope = Json.parseToJsonElement(bytes.decodeToString()).jsonObject
            val version = (envelope[VERSION] as? JsonPrimitive)?.intOrNull
            val iv = (envelope[IV] as? JsonPrimitive)?.content
            val ciphertext = (envelope[CIPHERTEXT] as? JsonPrimitive)?.content
            val key = existingKey().takeIf { version == ENVELOPE_VERSION }
            if (key == null || iv == null || ciphertext == null) {
                null
            } else {
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, Base64.getDecoder().decode(iv)))
                cipher.doFinal(Base64.getDecoder().decode(ciphertext))
            }
        }

    /** Removes the key, so nothing sealed with it can be opened again. */
    fun deleteKey() {
        keystoreOrNull { keyStore().deleteEntry(ALIAS) }
    }

    private fun existingKey(): SecretKey? = keyStore().getKey(ALIAS, null) as? SecretKey

    private fun newKey(): SecretKey {
        val spec =
            KeyGenParameterSpec
                .Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_BITS)
                .build()
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generator.init(spec)
        return generator.generateKey()
    }

    private fun keyStore(): KeyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
}

// The Keystore reports its failures as checked security exceptions, as ProviderException or, while it loads, as
// IOException; the envelope's as serialization or argument errors. Each means the same here: no result.
private inline fun <T> keystoreOrNull(block: () -> T): T? =
    try {
        block()
    } catch (_: GeneralSecurityException) {
        null
    } catch (_: ProviderException) {
        null
    } catch (_: IOException) {
        null
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

// The read failures that mean the file can never be opened (sign-in decision S6) give null: tampered bytes, a key the
// Keystore invalidated or cannot recover, a malformed envelope. Every other failure may pass by the next attempt.
private inline fun openedOrNull(block: () -> ByteArray?): ByteArray? =
    try {
        block()
    } catch (_: AEADBadTagException) {
        null
    } catch (_: KeyPermanentlyInvalidatedException) {
        null
    } catch (_: UnrecoverableKeyException) {
        null
    } catch (_: InvalidAlgorithmParameterException) {
        null
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    } catch (failure: GeneralSecurityException) {
        throw IOException(failure)
    } catch (failure: ProviderException) {
        throw IOException(failure)
    }

private const val KEYSTORE = "AndroidKeyStore"
private const val ALIAS = "sign_in"
private const val TRANSFORMATION = "AES/GCM/NoPadding"
private const val KEY_BITS = 256
private const val TAG_BITS = 128
private const val ENVELOPE_VERSION = 1
private const val VERSION = "version"
private const val IV = "iv"
private const val CIPHERTEXT = "ciphertext"

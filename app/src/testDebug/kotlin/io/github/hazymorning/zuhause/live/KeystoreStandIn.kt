package io.github.hazymorning.zuhause.live

import android.security.keystore.KeyGenParameterSpec
import java.io.InputStream
import java.io.OutputStream
import java.security.Key
import java.security.KeyStoreSpi
import java.security.Provider
import java.security.SecureRandom
import java.security.Security
import java.security.cert.Certificate
import java.security.spec.AlgorithmParameterSpec
import java.util.Collections
import java.util.Date
import java.util.Enumeration
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.KeyGenerator
import javax.crypto.KeyGeneratorSpi
import javax.crypto.SecretKey

/**
 * The JVM has no Android Keystore. This stand-in answers to its name with keys held in memory, so the app's own
 * encryption runs unchanged in the live check; the keys never leave the process, as on a phone.
 */
@Suppress("Deprecation") // The unit tests' Provider has only this constructor.
class KeystoreStandIn : Provider(KEYSTORE, 1.0, "Keys in memory in place of the Android Keystore") {
    init {
        put("KeyStore.$KEYSTORE", Keys::class.java.name)
        put("KeyGenerator.AES", Generator::class.java.name)
    }

    @Suppress("TooManyFunctions") // KeyStoreSpi's abstract methods; only keys are ever stored.
    class Keys : KeyStoreSpi() {
        override fun engineGetKey(alias: String, password: CharArray?): Key? = keys[alias]

        override fun engineContainsAlias(alias: String): Boolean = keys.containsKey(alias)

        override fun engineDeleteEntry(alias: String) {
            keys.remove(alias)
        }

        override fun engineAliases(): Enumeration<String> = Collections.enumeration(keys.keys.toList())

        override fun engineSize(): Int = keys.size

        override fun engineIsKeyEntry(alias: String): Boolean = keys.containsKey(alias)

        override fun engineIsCertificateEntry(alias: String): Boolean = false

        override fun engineGetCertificateChain(alias: String): Array<Certificate>? = null

        override fun engineGetCertificate(alias: String): Certificate? = null

        override fun engineGetCertificateAlias(cert: Certificate): String? = null

        override fun engineGetCreationDate(alias: String): Date? = null

        override fun engineLoad(stream: InputStream?, password: CharArray?) = Unit

        override fun engineStore(stream: OutputStream, password: CharArray) = unsupported()

        override fun engineSetKeyEntry(alias: String, key: Key, password: CharArray?, chain: Array<Certificate>?) =
            unsupported()

        override fun engineSetKeyEntry(alias: String, key: ByteArray, chain: Array<Certificate>?) = unsupported()

        override fun engineSetCertificateEntry(alias: String, cert: Certificate) = unsupported()

        private fun unsupported(): Nothing = throw UnsupportedOperationException("The app only generates keys")
    }

    class Generator : KeyGeneratorSpi() {
        private var alias: String? = null
        private var size = 0

        override fun engineInit(params: AlgorithmParameterSpec, random: SecureRandom?) {
            val spec = params as KeyGenParameterSpec
            alias = spec.keystoreAlias
            size = spec.keySize
        }

        override fun engineInit(random: SecureRandom?) = Unit

        override fun engineInit(keysize: Int, random: SecureRandom?) = Unit

        override fun engineGenerateKey(): SecretKey {
            val software = KeyGenerator.getInstance("AES", SOFTWARE)
            software.init(size)
            return software.generateKey().also { key -> keys[checkNotNull(alias)] = key }
        }
    }

    companion object {
        private val keys = ConcurrentHashMap<String, SecretKey>()

        /** Answers for the Android Keystore from now on, in this process. */
        fun install() {
            if (Security.getProvider(KEYSTORE) == null) Security.addProvider(KeystoreStandIn())
        }
    }
}

private const val KEYSTORE = "AndroidKeyStore"
private const val SOFTWARE = "SunJCE"

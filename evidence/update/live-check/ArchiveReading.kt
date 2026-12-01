package io.github.hazymorning.zuhause.live

import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.content.pm.SigningInfo
import android.os.storage.StorageManager
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowApplicationPackageManager
import org.robolectric.shadows.ShadowStorageManager
import java.io.File
import java.security.MessageDigest
import java.util.Base64
import java.util.UUID

/**
 * A package manager that reads an APK archive as the phone's does, through the SDK's own aapt2 and apksigner, where
 * Robolectric reads none; and that looks a signing certificate up among the installed package's signers.
 */
@Implements(className = "android.app.ApplicationPackageManager", isInAndroidSdk = false)
class ArchiveReading : ShadowApplicationPackageManager() {
    // Null where the tools refuse the archive, as the platform's parser refuses it.
    @Implementation
    override fun getPackageArchiveInfo(archiveFilePath: String, flags: Int): PackageInfo? {
        val badging = sdkTool("aapt2", "dump", "badging", archiveFilePath)
        val certificates = sdkTool("apksigner", "verify", "--print-certs-pem", archiveFilePath)
        if (badging == null || certificates == null) return null
        val signing = SigningInfo()
        val signers = pemCertificate.findAll(certificates).map { Signature(it.decoded) }.toList()
        shadowOf(signing).setSignatures(signers.toTypedArray())
        return PackageInfo().apply {
            packageName = badging.attribute("name")
            longVersionCode = badging.attribute("versionCode").toLong()
            versionName = badging.attribute("versionName")
            if (flags and PackageManager.GET_SIGNING_CERTIFICATES != 0) signingInfo = signing
        }
    }

    @Implementation
    @Suppress("ProtectedMemberInFinalClass") // Robolectric calls shadow implementations that are protected.
    protected fun hasSigningCertificate(packageName: String, certificate: ByteArray, type: Int): Boolean {
        check(type == PackageManager.CERT_INPUT_SHA256)
        val installed = getInternalMutablePackageInfo(packageName)?.signingInfo?.signingCertificateHistory
        val sha256 = MessageDigest.getInstance("SHA-256")
        return installed.orEmpty().any { sha256.digest(it.toByteArray()).contentEquals(certificate) }
    }
}

private val pemCertificate = Regex("-----BEGIN CERTIFICATE-----([^-]+)-----END CERTIFICATE-----")

private val MatchResult.decoded: ByteArray get() = Base64.getMimeDecoder().decode(groupValues[1])

// An attribute of the package line, the first of aapt2's badging.
private fun String.attribute(name: String): String =
    checkNotNull(Regex("""\b$name='([^']*)'""").find(lineSequence().first())).groupValues[1]

private fun sdkTool(name: String, vararg arguments: String): String? {
    val tool = File(checkNotNull(System.getenv("ANDROID_HOME")), "build-tools/37.0.0/$name")
    val process = ProcessBuilder(tool.path, *arguments).redirectErrorStream(true).start()
    val output = process.inputStream.bufferedReader().readText()
    return output.takeIf { process.waitFor() == 0 }
}

/** Storage with as many free bytes as [allocatable] says, where Robolectric's storage manager knows no volume. */
@Implements(StorageManager::class)
class StorageRoom : ShadowStorageManager() {
    @Implementation
    protected fun getUuidForPath(path: File): UUID = StorageManager.UUID_DEFAULT

    @Implementation
    protected fun getAllocatableBytes(storageUuid: UUID): Long = allocatable

    companion object {
        var allocatable = Long.MAX_VALUE
    }
}

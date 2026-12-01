package io.github.hazymorning.zuhause.update

import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageInstaller.SessionParams
import android.content.pm.PackageManager
import android.content.pm.PackageManager.CERT_INPUT_SHA256
import android.net.Uri
import android.os.Build.VERSION.SDK_INT
import android.os.Build.VERSION_CODES
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest

// The update directory (update decision S4): `<versionCode>.part` while downloading, `<versionCode>.apk` once
// verified. Every function here does I/O and runs on the IO dispatcher.

private val updateFileName = Regex("([0-9]+)\\.apk")

internal fun File.updateFileOf(versionCode: Long) = File(this, "$versionCode.apk")

internal val File.versionCode: Long?
    get() = updateFileName.matchEntire(name)?.run { groupValues[1].toLongOrNull() }

/** Deletes every file in the directory but the update file of [versionCode]; true when that one is there. */
internal fun File.keepOnly(versionCode: Long?): Boolean {
    val kept = versionCode?.let(::updateFileOf)
    listFiles().orEmpty().filter { it != kept }.forEach(File::delete)
    return kept?.isFile == true
}

/**
 * The update directory as the last process left it (S4): a download in progress starts over, and an update file of
 * [own] or older goes. The newest update file above [own] stays when its archive can be read; it is returned with
 * its versionName.
 */
internal fun File.restore(packageManager: PackageManager, own: Long): Pair<File, String>? {
    val newest = listFiles().orEmpty().mapNotNull { file -> file.versionCode?.takeIf { it > own } }.maxOrNull()
    val versionName = newest?.let { packageManager.archiveOf(updateFileOf(it))?.versionName }
    keepOnly(newest.takeIf { versionName != null })
    return if (newest == null || versionName == null) null else updateFileOf(newest) to versionName
}

/**
 * Streams the APK the manifest names into [part] with [client], telling [progress] each fraction read; null when it
 * is whole and its hash is the manifest's, else why not. Only the network side throws.
 */
internal fun fetchApk(
    client: OkHttpClient,
    manifest: UpdateManifest,
    part: File,
    progress: (Float) -> Unit,
): UpdateError? =
    client.newCall(Request(manifest.apk.toHttpUrl())).execute().use { response ->
        if (!response.isSuccessful) return UpdateError.Unreachable
        val digest = MessageDigest.getInstance("SHA-256")
        val count =
            response.body.byteStream().use { input ->
                part.outputStream().use { output ->
                    input.copyAtMost(
                        limit = manifest.size,
                        output = output,
                        digest = digest,
                        progress = progress,
                    )
                }
            } ?: return UpdateError.NoSpace
        if (count == manifest.size && digest.digest().toHexString() == manifest.sha256) null else UpdateError.Damaged
    }

// Returns the count read, which is above [limit] when there was more, or null when [output] could not be written.
private fun InputStream.copyAtMost(
    limit: Long,
    output: OutputStream,
    digest: MessageDigest,
    progress: (Float) -> Unit,
): Long? {
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var count = 0L
    var read = read(buffer)
    while (read >= 0 && count + read <= limit) {
        count += read
        digest.update(buffer, 0, read)
        try {
            output.write(buffer, 0, read)
        } catch (_: IOException) {
            return null
        }
        progress(count.toFloat() / limit)
        read = read(buffer)
    }
    return if (read >= 0) count + read else count
}

/**
 * Null when the archive in [file] is the version of this app the manifest names, signed by this app's own signer
 * (S5). Where the archive gives no signer, the platform's own certificate match is the check.
 */
internal fun PackageManager.verify(file: File, manifest: UpdateManifest, packageName: String): UpdateError? {
    val info = archiveOf(file) ?: return UpdateError.Damaged
    val signing = info.signingInfo
    val sha256 = MessageDigest.getInstance("SHA-256")
    val isOwnSigner =
        when {
            signing == null -> {
                true
            }

            signing.hasMultipleSigners() -> {
                false
            }

            else -> {
                signing.signingCertificateHistory.any { certificate ->
                    hasSigningCertificate(packageName, sha256.digest(certificate.toByteArray()), CERT_INPUT_SHA256)
                }
            }
        }
    val isOwn = info.packageName == packageName && info.longVersionCode == manifest.versionCode && isOwnSigner
    return if (isOwn) null else UpdateError.Foreign
}

internal fun PackageManager.archiveOf(file: File): PackageInfo? =
    getPackageArchiveInfo(file.path, PackageManager.GET_SIGNING_CERTIFICATES)

/** Abandons the session [id] unless it has ended or expired, when abandoning it would throw. */
internal fun PackageInstaller.abandonIfOpen(id: Int) {
    if (getSessionInfo(id) != null) abandonSession(id)
}

/** A session that holds [file], for this app, ready to commit; null when it cannot be written. */
internal fun PackageInstaller.stage(file: File, packageName: String, origin: String?): Int? {
    val originUri = origin?.let(Uri::parse)
    val params =
        SessionParams(SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(packageName)
            setSize(file.length())
            setInstallReason(PackageManager.INSTALL_REASON_USER)
            setOriginatingUri(originUri)
            if (SDK_INT >= VERSION_CODES.S) setRequireUserAction(SessionParams.USER_ACTION_NOT_REQUIRED)
            if (SDK_INT >= VERSION_CODES.TIRAMISU) setPackageSource(PackageInstaller.PACKAGE_SOURCE_DOWNLOADED_FILE)
        }
    var id: Int? = null
    return try {
        id = createSession(params)
        openSession(id).use { session ->
            session.openWrite("base.apk", 0, file.length()).use { output ->
                file.inputStream().use { it.copyTo(output) }
                session.fsync(output)
            }
        }
        id
    } catch (_: IOException) {
        id?.let(::abandonSession)
        null
    }
}

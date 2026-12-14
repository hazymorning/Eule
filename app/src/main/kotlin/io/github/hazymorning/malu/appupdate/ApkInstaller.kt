package io.github.hazymorning.malu.appupdate

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.content.pm.PackageManager.CERT_INPUT_RAW_X509
import android.content.pm.PackageManager.PackageInfoFlags
import android.os.Build
import java.io.File
import java.io.IOException

class ApkInstaller(private val app: Context) {
    // Android updates the app only from the same package name and key; another name installs as a new app.
    fun isOurs(apk: File): Boolean {
        val pm = app.packageManager

        // Android 10 reads an archive's certificates only for GET_SIGNATURES.
        @Suppress("DEPRECATION")
        val flags = PackageManager.GET_SIGNING_CERTIFICATES or PackageManager.GET_SIGNATURES
        val info = archive(apk, flags) ?: return false
        val signing = info.signingInfo ?: return false
        val signers = with(signing) { if (hasMultipleSigners()) apkContentsSigners else signingCertificateHistory }
        return info.packageName == app.packageName &&
            signers.orEmpty().any { pm.hasSigningCertificate(app.packageName, it.toByteArray(), CERT_INPUT_RAW_X509) }
    }

    /** Whether [apk] is a later build than this app; an older one, or this one again, is no update. */
    fun isUpgrade(apk: File): Boolean {
        val pm = app.packageManager
        val info = archive(apk, 0) ?: return false
        val installed =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(app.packageName, PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(app.packageName, 0)
            }
        return info.longVersionCode > installed.longVersionCode
    }

    private fun archive(apk: File, flags: Int): PackageInfo? {
        val pm = app.packageManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageArchiveInfo(apk.path, PackageInfoFlags.of(flags.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageArchiveInfo(apk.path, flags)
        }
    }

    /** Uses a session: ACTION_VIEW did not install updates on Android 16. */
    fun install(apk: File, version: String) {
        val installer = app.packageManager.packageInstaller
        installer.mySessions.forEach { installer.abandonSession(it.sessionId) }
        val params =
            PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setAppPackageName(app.packageName)
                setSize(apk.length())
                setInstallReason(PackageManager.INSTALL_REASON_USER)
            }
        val id =
            try {
                installer.createSession(params)
            } catch (e: SecurityException) {
                throw IOException("Android refused an install session", e)
            }
        try {
            installer.openSession(id).use { session ->
                apk.inputStream().use { input ->
                    session.openWrite(apk.name, 0, apk.length()).use { output ->
                        input.copyTo(output)
                        session.fsync(output)
                    }
                }
                session.commit(UpdateResultReceiver.pending(app, id, version).intentSender)
            }
        } catch (e: IOException) {
            installer.abandonSession(id)
            throw e
        } catch (e: RuntimeException) {
            // SecurityException or IllegalStateException from a closed session.
            installer.abandonSession(id)
            throw IOException("Android refused the install session", e)
        }
    }
}

package io.github.hazymorning.zuhause.live

import android.app.Application
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkInfo
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import io.github.hazymorning.zuhause.update.InstallPath
import io.github.hazymorning.zuhause.update.Update
import io.github.hazymorning.zuhause.update.UpdateError
import io.github.hazymorning.zuhause.update.UpdatePhase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNetworkInfo
import java.io.File
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Runs the update's check, download and verification against a local server, each step as a fresh process on the
 * files the last one left: it serves /tmp/zuhause/update/served (update.json beside the next version's APK, and one
 * manifest per failure; serve.sh writes it), installs this app as version 1 signed like that APK, and points the
 * update address at each manifest in turn. It prints each outcome and fails on one that differs from update decision
 * S3 to S6. Kept out of the repository: copy it with ArchiveReading.kt into app/src/testDebug/kotlin/.../live/, run
 * `./gradlew :app:liveCheck --tests '*UpdateLiveCheck'`, and delete both again.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, shadows = [ArchiveReading::class, StorageRoom::class])
class UpdateLiveCheck {
    private val base = RuntimeEnvironment.getApplication()
    private val packageManager = shadowOf(base.packageManager)
    private val connectivity = shadowOf(base.getSystemService(ConnectivityManager::class.java))
    private val directory = File(base.noBackupFilesDir, "update")
    private val served = File("/tmp/zuhause/update/served").takeIf { it.isDirectory }
    private val requests = ConcurrentHashMap<String, AtomicInteger>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val origin = "http://127.0.0.1:$PORT"
    private val latest = "$origin/update.json"
    private val ready = UpdatePhase.Ready(NEXT_NAME, InstallPath.Silent, isNoticeDue = false)
    private val damaged = UpdatePhase.Failed(UpdateError.Damaged)
    private val foreign = UpdatePhase.Failed(UpdateError.Foreign)
    private val unreachable = UpdatePhase.Failed(UpdateError.Unreachable)

    @Test
    fun check() {
        assumeTrue("Nothing served: run serve.sh first", served != null)
        val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), PORT), 0)
        server.createContext("/", ::serve)
        server.start()
        try {
            installOwn()
            setMetered(isMetered = false)
            checkReady()
            checkFailures()
            checkMeteredAndInstalled()
        } finally {
            scope.cancel()
            server.stop(0)
        }
    }

    private fun checkReady() {
        expect(what = "a valid update (S3.3, S4, S5)", address = latest, phase = ready, download = NEXT_APK)
        packageManager.setCanRequestPackageInstalls(false)
        val needsAllow = ready.copy(path = InstallPath.NeedsAllow, isNoticeDue = true)
        expect(what = "process start without the allow (S4, S6)", address = latest, phase = needsAllow)
        packageManager.setCanRequestPackageInstalls(true)
        statuses(expect(what = "process start with the update file (S4)", address = latest, phase = ready))
        expect(what = "process start after a blocked install", address = latest, phase = ready, download = NEXT_APK)
        val waiting = ready.copy(path = InstallPath.SystemDialog, isNoticeDue = true)
        woken(what = "a status for the user wakes a fresh process", PackageInstaller.STATUS_PENDING_USER_ACTION, waiting)
        val blocked = UpdatePhase.Failed(UpdateError.Blocked)
        woken(what = "a blocked status wakes a fresh process", PackageInstaller.STATUS_FAILURE_BLOCKED, blocked)
        expect(what = "process start after that", address = latest, phase = ready, download = NEXT_APK)
        expect(what = "an unreachable address keeps a ready update", address = CLOSED, phase = ready)
        expect(what = "an older version (S3.1)", address = "$origin/older.json", phase = UpdatePhase.UpToDate)
        val absolute = "$origin/absolute-apk.json"
        expect(what = "an absolute apk address", address = absolute, phase = ready, download = NEXT_APK)
        expect(what = "no release yet (404)", address = "$origin/missing.json", phase = UpdatePhase.UpToDate)
    }

    private fun checkFailures() {
        StorageRoom.allocatable = File(served, NEXT_APK).length()
        val noSpace = UpdatePhase.Failed(UpdateError.NoSpace)
        expect(what = "room for the update file only, not the session's copy", address = latest, phase = noSpace)
        StorageRoom.allocatable = Long.MAX_VALUE
        expect(what = "a wrong hash", address = "$origin/wrong-hash.json", phase = damaged, download = NEXT_APK)
        val small = "$origin/size-too-small.json"
        expect(what = "a size one byte too small", address = small, phase = damaged, download = NEXT_APK)
        val large = "$origin/size-too-large.json"
        expect(what = "a size one byte too large", address = large, phase = damaged, download = NEXT_APK)
        val wrongPackage = "$origin/wrong-package.json"
        expect(what = "a wrong package", address = wrongPackage, phase = foreign, download = "Zuhause-foreign.apk")
        val wrongSigner = "$origin/wrong-signer.json"
        expect(what = "a wrong signer", address = wrongSigner, phase = foreign, download = "Zuhause-other-signer.apk")
        val otherVersion = "$origin/archive-says-other-version.json"
        expect(what = "an archive of another version", address = otherVersion, phase = foreign, download = NEXT_APK)
        expect(what = "an apk with another scheme", address = "$origin/apk-other-scheme.json", phase = unreachable)
        expect(what = "a malformed manifest", address = "$origin/malformed.json", phase = unreachable)
        expect(what = "a manifest over 16 KiB", address = "$origin/oversized.json", phase = unreachable)
        expect(what = "an unreachable address", address = CLOSED, phase = unreachable)
    }

    private fun checkMeteredAndInstalled() {
        setMetered(isMetered = true)
        val available = UpdatePhase.Available(NEXT_NAME, File(served, NEXT_APK).length())
        val update = expect(what = "a metered network", address = latest, phase = available)
        update.download()
        awaitMain("the download after the tap", WAIT_TIMEOUT) { update.state.value.phase is UpdatePhase.Ready }
        report("  download(): ${update.state.value.phase}, files ${files()}")
        setMetered(isMetered = false)
        packageManager.getInternalMutablePackageInfo(base.packageName).apply {
            longVersionCode = 2
            versionName = NEXT_NAME
        }
        expect(what = "the new version starts (S13)", address = latest, phase = UpdatePhase.Installed(NEXT_NAME))
    }

    // A fresh Update; it returns once the first check settled. A ready phase keeps the next version's update file.
    private fun expect(what: String, address: String, phase: UpdatePhase, download: String? = null): Update {
        val application = checkNotNull(packageManager.getInternalMutablePackageInfo(base.packageName).applicationInfo)
        application.metaData.putString("io.github.hazymorning.zuhause.update.ADDRESS", address)
        val manifest = address.substringAfterLast('/')
        val before = requests.mapValues { it.value.get() }
        val update = Update(base, scope, MutableStateFlow(true))
        // A check that ends elsewhere is reported below.
        runCatching {
            awaitMain("$phase from $manifest", WAIT_TIMEOUT) {
                val isAsked = requests[manifest]?.get() != before[manifest]
                (isAsked || phase is UpdatePhase.Failed) && update.state.value.phase == phase
            }
        }
        idle(SETTLE)
        val downloads = requests.filter { it.key.endsWith(".apk") && it.value.get() != before[it.key] }.keys
        val files = if (phase is UpdatePhase.Ready) listOf("2.apk") else emptyList()
        val isExpected = update.state.value.phase == phase && files() == files && downloads == setOfNotNull(download)
        val sessions = base.packageManager.packageInstaller.mySessions.size
        val outcome = "${update.state.value.phase}, files ${files()}, downloads $downloads, sessions $sessions"
        report("${if (isExpected) "ok  " else "FAIL"} $what: $outcome")
        check(isExpected) { "$what: expected $phase, files $files, downloads ${listOfNotNull(download)}" }
        return update
    }

    // The install session statuses of S6, as the platform sends them to the update receiver. A commit is not run:
    // Robolectric answers it at once through the receiver, which needs App.
    private fun statuses(update: Update) {
        for (status in listOf(PackageInstaller.STATUS_PENDING_USER_ACTION, PackageInstaller.STATUS_FAILURE_ABORTED)) {
            update.receive(Intent().putExtra(PackageInstaller.EXTRA_STATUS, status))
            idle(SETTLE)
            report("  status $status: ${update.state.value.phase}, files ${files()}")
        }
        update.acknowledge()
        report("  acknowledge(): ${update.state.value.phase}")
        update.receive(Intent().putExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE_BLOCKED))
        idle(SETTLE)
        report("  status ${PackageInstaller.STATUS_FAILURE_BLOCKED}: ${update.state.value.phase}, files ${files()}")
        check(update.state.value.phase == UpdatePhase.Failed(UpdateError.Blocked) && files().isEmpty())
    }

    // A status that wakes a fresh process, which has not read its update directory yet and is not started (S1, S6).
    private fun woken(what: String, status: Int, phase: UpdatePhase) {
        val update = Update(base, scope, MutableStateFlow(false))
        update.receive(Intent().putExtra(PackageInstaller.EXTRA_STATUS, status))
        idle(SETTLE)
        val files = if (phase is UpdatePhase.Ready) listOf("2.apk") else emptyList()
        val isExpected = update.state.value.phase == phase && files() == files
        val sessions = base.packageManager.packageInstaller.mySessions.size
        report("${if (isExpected) "ok  " else "FAIL"} $what: ${update.state.value.phase}, files ${files()}, sessions $sessions")
        check(isExpected) { "$what: expected $phase, files $files" }
    }

    private fun serve(exchange: HttpExchange) {
        val name = exchange.requestURI.path.removePrefix("/")
        requests.getOrPut(name) { AtomicInteger() }.incrementAndGet()
        val file = File(served, name)
        exchange.use {
            if (file.isFile) {
                exchange.sendResponseHeaders(HTTP_OK, file.length())
                file.inputStream().use { input -> input.copyTo(exchange.responseBody) }
            } else {
                exchange.sendResponseHeaders(HTTP_NOT_FOUND, NO_BODY)
            }
        }
    }

    // This app as version 1, signed with the key that signed the next version.
    private fun installOwn() {
        val next = File(served, NEXT_APK).path
        val archive = base.packageManager.getPackageArchiveInfo(next, PackageManager.GET_SIGNING_CERTIFICATES)
        packageManager.getInternalMutablePackageInfo(base.packageName).signingInfo = checkNotNull(archive).signingInfo
        packageManager.setCanRequestPackageInstalls(true)
        val own = base.packageManager.getPackageInfo(base.packageName, 0)
        report("== update: installed ${own.packageName} ${own.longVersionCode} (${own.versionName.orEmpty()})")
    }

    @Suppress("DEPRECATION") // Robolectric's isActiveNetworkMetered reads the active NetworkInfo.
    private fun setMetered(isMetered: Boolean) {
        val type = if (isMetered) ConnectivityManager.TYPE_MOBILE else ConnectivityManager.TYPE_WIFI
        val info = ShadowNetworkInfo.newInstance(NetworkInfo.DetailedState.CONNECTED, type, 0, true, true)
        connectivity.setActiveNetworkInfo(info)
        connectivity.setDefaultNetworkActive(true)
    }

    private fun files() = directory.list().orEmpty().sorted()
}

private const val NEXT_APK = "Zuhause-next.apk"
private const val NEXT_NAME = "0.1.0-gate0-next"

// The emulator run serves its manifest on this port too (update decision S11.3); nothing listens on port 9.
private const val PORT = 8765
private const val CLOSED = "http://127.0.0.1:9/update.json"
private const val HTTP_OK = 200
private const val HTTP_NOT_FOUND = 404
private const val NO_BODY = -1L
private val SETTLE = 300.milliseconds
private val WAIT_TIMEOUT = 30.seconds

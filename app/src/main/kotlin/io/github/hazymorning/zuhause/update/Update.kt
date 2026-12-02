package io.github.hazymorning.zuhause.update

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.os.Build.VERSION.SDK_INT
import android.os.Build.VERSION_CODES
import android.os.storage.StorageManager
import androidx.core.content.IntentCompat
import io.github.hazymorning.zuhause.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import java.io.File
import java.io.IOException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * Keeps this app up to date from the update address (update decision): checks each time MainActivity starts once
 * the last settled check is old enough, downloads and verifies the newer version in the update directory, and
 * installs it through one install session at a leave or a tap. The update directory is its only stored state; the
 * rest lives as long as the process. Its private fields are read and written on the main thread only.
 */
@Suppress("InjectDispatcher") // Downloading, verifying and staging are file and network I/O, put on IO here.
class Update(
    context: Context,
    private val scope: CoroutineScope,
    @Suppress("NonBooleanPropertyPrefixedWithIs") // App's flow of the same name.
    private val isStarted: StateFlow<Boolean>,
) {
    private val context = context.applicationContext
    private val packageManager = context.packageManager
    private val installer = packageManager.packageInstaller

    // One call for the own version and the update address: the version is in the first state Settings reads.
    private val own = packageManager.ownPackageInfo(context.packageName)
    private val address =
        own.applicationInfo
            ?.metaData
            ?.getString(ADDRESS)
            ?.toHttpUrlOrNull()
    private val checkInterval = context.resources.getInteger(R.integer.update_check_interval_hours).hours
    private val timeout = context.resources.getInteger(R.integer.update_timeout_seconds).seconds
    private val manifestMaxBytes = context.resources.getInteger(R.integer.update_manifest_max_bytes).toLong()
    private val apkMaxBytes = context.resources.getInteger(R.integer.update_apk_max_bytes).toLong()
    private val directory by lazy { File(this.context.noBackupFilesDir, "update") }

    // Built on first use, on IO. A redirect that changes the scheme is returned, not followed: it fails the request.
    private val manifestClient by lazy {
        OkHttpClient
            .Builder()
            .followSslRedirects(false)
            .connectTimeout(timeout)
            .readTimeout(timeout)
            .callTimeout(timeout)
            .build()
    }
    private val apkClient by lazy { manifestClient.newBuilder().callTimeout(Duration.ZERO).build() }

    private val mutableState =
        MutableStateFlow(UpdateState(version = own.versionName.orEmpty(), phase = UpdatePhase.UpToDate))
    val state: StateFlow<UpdateState> = mutableState.asStateFlow()

    private var file: File? = null
    private var origin: String? = null
    private var available: UpdateManifest? = null
    private var stagedSession: Int? = null
    private var isTapped = false
    private var lastSettled: TimeMark? = null
    private var forcedDialog: Long? = null
    private var job: Job? = null
    private var staging: Job? = null

    private val installPath: InstallPath
        get() =
            when {
                !packageManager.canRequestPackageInstalls() -> InstallPath.NeedsAllow
                SDK_INT < VERSION_CODES.S -> InstallPath.SystemDialog
                forcedDialog != null && forcedDialog == file?.versionCode -> InstallPath.SystemDialog
                else -> InstallPath.Silent
            }

    // The update directory as the last process left it. A status that wakes a fresh process waits for it.
    private val restored =
        scope.launch {
            val isInstalled = withContext(Dispatchers.IO) { directory.updateFileOf(own.longVersionCode).isFile }
            if (isInstalled) mutableState.update { it.copy(phase = UpdatePhase.Installed(it.version)) }
            val ready =
                withContext(Dispatchers.IO) {
                    installer.mySessions.forEach { installer.abandonSession(it.sessionId) }
                    directory.restore(packageManager, own.longVersionCode)
                }
            ready?.let { (file, versionName) -> enterReady(ready = file, versionName = versionName, origin = null) }
        }

    init {
        scope.launch {
            restored.join()
            isStarted.collect { started ->
                if (started) {
                    val path = installPath
                    mutableState.update { it.withPath(path) }
                    val isDue = lastSettled.let { it == null || it.elapsedNow() >= checkInterval }
                    if (isDue && job?.isActive != true) job = scope.launch { check() }
                }
            }
        }
    }

    /**
     * The update row's tap: downloads the update that waits on a metered network, else checks now. Nothing starts while
     * a check or a download is under way.
     */
    fun fetch() {
        if (job?.isActive == true) return
        val manifest = available
        if (manifest == null) mutableState.update { it.checking() }
        job = scope.launch { if (manifest == null) check() else download(manifest) }
    }

    /** "Update now" (Silent) or "Install" (SystemDialog): commits the staged session. */
    fun install() {
        val path = installPath
        mutableState.update { it.withPath(path) }
        val phase = state.value.phase
        if (phase is UpdatePhase.Ready && phase.path != InstallPath.NeedsAllow) {
            isTapped = true
            scope.launch {
                staging?.join()
                commit()
            }
        }
    }

    /** The user left the app of their own choice: a ready update installs now when it can without them. */
    fun leave() {
        val path = installPath
        mutableState.update { it.withPath(path) }
        val phase = state.value.phase
        if (phase is UpdatePhase.Ready && phase.path == InstallPath.Silent) {
            isTapped = false
            commit()
        }
    }

    /** Settings has shown the update row. */
    fun acknowledge() {
        mutableState.update { it.withNotice(isDue = false) }
    }

    /** The status of a committed session, from [UpdateReceiver]; the job ends once it is handled. */
    fun receive(status: Intent): Job =
        scope.launch {
            restored.join()
            val code = status.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
            val wasTapped = isTapped
            isTapped = false
            if (code != PackageInstaller.STATUS_SUCCESS) {
                val path = installPath
                mutableState.update { it.installEnded(path) }
            }
            @SuppressLint("InlinedApi") // A key of an extra: below API 36.1 the extra is simply absent.
            val isVerificationFailure = status.hasExtra(PackageInstaller.EXTRA_DEVELOPER_VERIFICATION_FAILURE_REASON)
            when {
                code == PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                    // Android wants the user. Only a tap while the app is in front opens its dialog; otherwise this
                    // version waits for "Install" in Settings, and the notice says so, from a fresh session: the one
                    // that waits for the user would hold its copy of the APK until it expires.
                    val dialog = IntentCompat.getParcelableExtra(status, Intent.EXTRA_INTENT, Intent::class.java)
                    if (wasTapped && isStarted.value && dialog != null) {
                        dialog.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
                        context.startActivity(dialog)
                    } else {
                        installer.abandonIfOpen(status.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1))
                        forcedDialog = file?.versionCode
                        val path = installPath
                        mutableState.update { it.withPath(path).withNotice(isDue = true) }
                        stage()
                    }
                }

                code == PackageInstaller.STATUS_FAILURE_ABORTED && !isVerificationFailure -> {
                    stage()
                }

                // Success needs nothing: the new process finds itself Installed in the update directory.
                code != PackageInstaller.STATUS_SUCCESS -> {
                    val dropped = file
                    forget()
                    scope.launch(Dispatchers.IO) { dropped?.delete() }
                    val isBlocked = code == PackageInstaller.STATUS_FAILURE_BLOCKED || isVerificationFailure
                    val error = if (isBlocked) UpdateError.Blocked else UpdateError.InstallFailed
                    mutableState.update { it.failed(error) }
                }
            }
        }

    private suspend fun check() {
        val manifest =
            try {
                withContext(Dispatchers.IO) {
                    fetchManifest(
                        client = manifestClient,
                        address = address ?: throw IOException("No update address"),
                        maxBytes = manifestMaxBytes,
                        apkMaxBytes = apkMaxBytes,
                    )
                }
            } catch (_: IOException) {
                mutableState.update { it.failed(UpdateError.Unreachable) }
                return
            }
        val newer = manifest?.takeIf { it.versionCode > own.longVersionCode }
        val isKept = withContext(Dispatchers.IO) { directory.keepOnly(newer?.versionCode) }
        when {
            newer == null -> {
                forget()
                mutableState.update { it.upToDate() }
            }

            isKept -> {
                val kept = directory.updateFileOf(newer.versionCode)
                if (file != kept) enterReady(ready = kept, versionName = newer.versionName, origin = newer.apk)
            }

            else -> {
                forget()
                val connectivity = context.getSystemService(ConnectivityManager::class.java)
                if (connectivity.isActiveNetworkMetered) {
                    available = newer
                    mutableState.update { it.copy(phase = UpdatePhase.Available(newer.versionName, newer.size)) }
                } else {
                    download(newer)
                    return
                }
            }
        }
        lastSettled = TimeSource.Monotonic.markNow()
    }

    private suspend fun download(manifest: UpdateManifest) {
        available = null
        mutableState.update { it.copy(phase = UpdatePhase.Downloading(manifest.versionName, manifest.size, 0f)) }
        val target = directory.updateFileOf(manifest.versionCode)
        val error =
            withContext(Dispatchers.IO) {
                directory.mkdirs()
                val part = File(directory, "${manifest.versionCode}.part")
                val error =
                    try {
                        val storage = context.getSystemService(StorageManager::class.java)
                        val room = storage.getAllocatableBytes(storage.getUuidForPath(directory))
                        // Room for the update file and for the install session's copy of it.
                        if (room < manifest.size + manifest.size) {
                            UpdateError.NoSpace
                        } else {
                            val downloaded =
                                fetchApk(client = apkClient, manifest = manifest, part = part) { fraction ->
                                    val phase = UpdatePhase.Downloading(manifest.versionName, manifest.size, fraction)
                                    mutableState.update { it.copy(phase = phase) }
                                }
                            downloaded ?: packageManager.verify(part, manifest, context.packageName)
                        }
                    } catch (_: IOException) {
                        UpdateError.Unreachable
                    }
                val stored =
                    when {
                        error != null -> error
                        part.renameTo(target) -> null
                        else -> UpdateError.Damaged
                    }
                part.delete()
                stored
            }
        if (error == null) {
            enterReady(ready = target, versionName = manifest.versionName, origin = manifest.apk)
        } else {
            mutableState.update { it.failed(error) }
        }
        // Settled even when unreachable: a download cut short would otherwise start over at every return.
        lastSettled = TimeSource.Monotonic.markNow()
    }

    private fun enterReady(ready: File, versionName: String, origin: String?) {
        file = ready
        this.origin = origin
        val path = installPath
        mutableState.update { it.ready(versionName, path) }
        stage()
    }

    private fun stage() {
        val ready = file ?: return
        if (stagedSession != null || staging?.isActive == true) return
        staging =
            scope.launch {
                val id = withContext(Dispatchers.IO) { installer.stage(ready, context.packageName, origin) }
                when {
                    id == null -> Unit
                    file == ready -> stagedSession = id
                    else -> installer.abandonSession(id)
                }
            }
    }

    // An expired session (three days uncommitted) is staged again and commits at the next leave or tap.
    private fun commit() {
        val id = stagedSession?.takeIf { installer.getSessionInfo(it) != null }
        stagedSession = null
        if (id == null) {
            stage()
            return
        }
        // The installer adds the status to the intent.
        val mutable = if (SDK_INT >= VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or mutable
        val status = PendingIntent.getBroadcast(context, id, Intent(context, UpdateReceiver::class.java), flags)
        try {
            installer.openSession(id).use { it.commit(status.intentSender) }
            mutableState.update { it.installing() }
        } catch (_: IOException) {
            installer.abandonIfOpen(id)
            stage()
        }
    }

    private fun forget() {
        stagedSession?.let(installer::abandonIfOpen)
        stagedSession = null
        file = null
        origin = null
        available = null
    }
}

private const val ADDRESS = "io.github.hazymorning.zuhause.update.ADDRESS"

@Suppress("DEPRECATION") // The int overload is the only one below Android 13.
private fun PackageManager.ownPackageInfo(packageName: String): PackageInfo =
    if (SDK_INT >= VERSION_CODES.TIRAMISU) {
        getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(PackageManager.GET_META_DATA.toLong()))
    } else {
        getPackageInfo(packageName, PackageManager.GET_META_DATA)
    }

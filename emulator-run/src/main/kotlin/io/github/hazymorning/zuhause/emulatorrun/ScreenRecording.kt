package io.github.hazymorning.zuhause.emulatorrun

import android.os.ParcelFileDescriptor
import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File

private const val TIME_LIMIT_SECONDS = 180
private const val START_TIMEOUT_MILLIS = 5_000L
private const val POLL_MILLIS = 50L

/** Records the screen into [file] while [block] runs. */
internal fun recordScreen(file: File, block: () -> Unit) {
    val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
    val recorder = automation.executeShellCommand("screenrecord --time-limit $TIME_LIMIT_SECONDS ${file.absolutePath}")
    val deadline = SystemClock.uptimeMillis() + START_TIMEOUT_MILLIS
    while (!file.exists()) {
        check(SystemClock.uptimeMillis() < deadline) { "screenrecord did not start writing $file." }
        SystemClock.sleep(POLL_MILLIS)
    }
    try {
        block()
    } finally {
        automation.executeShellCommand("pkill -INT screenrecord").drain()
        // screenrecord closes its output once the file is complete.
        recorder.drain()
    }
}

private fun ParcelFileDescriptor.drain() {
    ParcelFileDescriptor.AutoCloseInputStream(this).use { it.readBytes() }
}

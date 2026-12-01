package io.github.hazymorning.zuhause.emulatorrun

import android.os.ParcelFileDescriptor
import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import java.io.File

private const val TIME_LIMIT_SECONDS = 180
private const val START_TIMEOUT_MILLIS = 5_000L
private const val POLL_MILLIS = 50L

// The emulator encodes in software, on the CPUs that the starting app keeps busy. Half the
// display's width and height is a quarter of that work.
private const val SCALE_DOWN = 2
private const val BIT_RATE = 4_000_000

// screenrecord drops what its encoder has not written yet when it is stopped, so the recording
// runs on for this long after the path.
private const val TAIL_MILLIS = 3_000L

/** Records the screen into [file] while [block] runs. */
internal fun recordScreen(file: File, block: () -> Unit) {
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    val device = UiDevice.getInstance(instrumentation)
    val size = "${even(device.displayWidth / SCALE_DOWN)}x${even(device.displayHeight / SCALE_DOWN)}"
    val automation = instrumentation.uiAutomation
    val recorder =
        automation.executeShellCommand(
            "screenrecord --size $size --bit-rate $BIT_RATE --time-limit $TIME_LIMIT_SECONDS ${file.absolutePath}",
        )
    val deadline = SystemClock.uptimeMillis() + START_TIMEOUT_MILLIS
    while (!file.exists()) {
        check(SystemClock.uptimeMillis() < deadline) { "screenrecord did not start writing $file." }
        SystemClock.sleep(POLL_MILLIS)
    }
    try {
        block()
        SystemClock.sleep(TAIL_MILLIS)
    } finally {
        automation.executeShellCommand("pkill -INT screenrecord").drain()
        // screenrecord closes its output once the file is complete.
        recorder.drain()
    }
}

// screenrecord rounds only its own default size down to even numbers, which the encoder needs.
private fun even(pixels: Int): Int = pixels - pixels % 2

private fun ParcelFileDescriptor.drain() {
    ParcelFileDescriptor.AutoCloseInputStream(this).use { it.readBytes() }
}

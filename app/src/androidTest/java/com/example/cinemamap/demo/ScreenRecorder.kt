package com.example.cinemamap.demo

import android.os.ParcelFileDescriptor
import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry

/** Starts and stops `screenrecord` from the shell user, without blocking on its output. */
class ScreenRecorder {
    private var running: ParcelFileDescriptor? = null

    val isRunning: Boolean get() = running != null

    /** Returns the uptime at which the recording was started; step times are relative to it. */
    fun start(path: String, bitRate: Int = 12_000_000): Long {
        check(running == null) { "screenrecord already running" }
        running = automation().executeShellCommand(
            "screenrecord --bit-rate $bitRate --time-limit 170 $path",
        )
        return SystemClock.uptimeMillis()
    }

    fun stop(closeWaitMs: Long = 1500) {
        val pfd = running ?: return
        running = null
        ParcelFileDescriptor.AutoCloseInputStream(automation().executeShellCommand("pkill -INT screenrecord"))
            .use { it.readBytes() }
        // screenrecord exits after writing the moov atom; its stdout closes then.
        ParcelFileDescriptor.AutoCloseInputStream(pfd).use { it.readBytes() }
        SystemClock.sleep(closeWaitMs)
    }

    private fun automation() = InstrumentationRegistry.getInstrumentation().uiAutomation
}

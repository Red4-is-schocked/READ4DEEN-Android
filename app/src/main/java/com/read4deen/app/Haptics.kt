package com.read4deen.app

import android.os.VibrationEffect
import android.os.Vibrator

/** Small vibration feedback, the Android counterpart of the iOS haptics. */
object Haptics {
    private fun vibrator(): Vibrator? =
        try { Graph.app.getSystemService(Vibrator::class.java) } catch (_: Exception) { null }

    private fun buzz(ms: Long, amplitude: Int) {
        val v = vibrator() ?: return
        if (!v.hasVibrator()) return
        try { v.vibrate(VibrationEffect.createOneShot(ms, amplitude)) } catch (_: Exception) { }
    }

    private fun pattern(timings: LongArray, amplitudes: IntArray) {
        val v = vibrator() ?: return
        if (!v.hasVibrator()) return
        try { v.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1)) } catch (_: Exception) { }
    }

    fun tap() = buzz(10, 70)

    fun press() = buzz(16, 130)

    /** Stronger buzz, used when a dhikr round is complete. */
    fun success() = pattern(longArrayOf(0, 35, 70, 60), intArrayOf(0, 160, 0, 255))

    fun error() = pattern(longArrayOf(0, 40, 60, 40, 60, 40), intArrayOf(0, 200, 0, 200, 0, 200))
}

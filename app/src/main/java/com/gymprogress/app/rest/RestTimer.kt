package com.gymprogress.app.rest

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object RestTimer {
    private val _endsAt = MutableStateFlow(0L)
    val endsAt: StateFlow<Long> = _endsAt

    fun start(seconds: Int) {
        _endsAt.value = SystemClock.elapsedRealtime() + seconds * 1000L
    }

    fun stop() {
        _endsAt.value = 0L
    }

    fun remainingSeconds(endsAt: Long, nowElapsed: Long = SystemClock.elapsedRealtime()): Int =
        (((endsAt - nowElapsed) / 1000L).toInt()).coerceAtLeast(0)

    fun notifyFinished(context: Context) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 350, 150, 350, 150, 350), -1))
        }
        runCatching {
            val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100)
            tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 350)
            android.os.Handler(context.mainLooper).postDelayed({ tone.release() }, 1200)
        }
    }
}

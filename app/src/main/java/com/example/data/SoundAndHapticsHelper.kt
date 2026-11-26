package com.example.data

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class SoundAndHapticsHelper(private val context: Context) {

    @Volatile
    private var toneGenerator: ToneGenerator? = null

    private fun getOrCreateToneGenerator(): ToneGenerator? {
        val existing = toneGenerator
        if (existing != null) return existing
        return synchronized(this) {
            toneGenerator ?: runCatching {
                ToneGenerator(AudioManager.STREAM_NOTIFICATION, 70)
            }.getOrNull()?.also { toneGenerator = it }
        }
    }

    fun notifyTimerComplete(soundEnabled: Boolean) {
        if (soundEnabled) {
            runCatching {
                getOrCreateToneGenerator()?.startTone(ToneGenerator.TONE_PROP_ACK, 240)
            }
        }
        vibrateShort()
    }

    fun vibrateShort() {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(70L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(70L)
            }
        }
    }

    fun release() {
        synchronized(this) {
            runCatching { toneGenerator?.release() }
            toneGenerator = null
        }
    }
}

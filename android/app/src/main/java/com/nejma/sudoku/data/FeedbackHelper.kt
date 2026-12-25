package com.nejma.sudoku.data

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings

/**
 * Lightweight, respectful haptic & ceramic-click sound helper.
 * Honors Workshop toggles and Android's reduced-motion animator scale.
 */
class FeedbackHelper(private val context: Context) {

    private var toneGenerator: ToneGenerator? = null

    fun isSystemReducedMotion(): Boolean {
        return runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    fun lightTap(haptics: Boolean, sound: Boolean) {
        if (haptics) vibrate(12L, 60)
        if (sound) playTone(ToneGenerator.TONE_PROP_BEEP, 22)
    }

    fun placeDigit(haptics: Boolean, sound: Boolean) {
        if (haptics) vibrate(18L, 110)
        if (sound) playTone(ToneGenerator.TONE_PROP_ACK, 30)
    }

    fun gentleError(haptics: Boolean, sound: Boolean) {
        if (haptics) vibrate(40L, 120)
        if (sound) playTone(ToneGenerator.TONE_SUP_ERROR, 55)
    }

    fun houseComplete(haptics: Boolean, sound: Boolean) {
        if (haptics) vibrate(32L, 150)
        if (sound) playTone(ToneGenerator.TONE_PROP_BEEP2, 70)
    }

    fun winChime(haptics: Boolean, sound: Boolean) {
        if (haptics) vibrate(65L, 190)
        if (sound) playTone(ToneGenerator.TONE_PROP_PROMPT, 140)
    }

    @Suppress("DEPRECATION")
    private fun vibrate(ms: Long, amplitude: Int) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(ms, amplitude.coerceIn(1, 255)))
            } else {
                vibrator.vibrate(ms)
            }
        }
    }

    private fun playTone(toneType: Int, durationMs: Int) {
        runCatching {
            if (toneGenerator == null) {
                toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 22)
            }
            toneGenerator?.startTone(toneType, durationMs)
        }
    }

    fun release() {
        runCatching { toneGenerator?.release() }
        toneGenerator = null
    }
}

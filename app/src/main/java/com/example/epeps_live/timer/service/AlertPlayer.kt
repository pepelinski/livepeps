package com.example.epeps_live.timer.service

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.epeps_live.timer.domain.PhaseKind

/**
 * Beeps and buzzes for the timer. Sound and vibration are independent, so all four combinations
 * (both, sound only, vibration only, silent) work. Tones are generated, no audio files needed.
 */
class AlertPlayer(context: Context, private val sound: Boolean, private val vibration: Boolean) {
    private val tone: ToneGenerator? =
        if (sound) runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 100) }.getOrNull() else null
    private val vibrator: Vibrator? =
        if (vibration) context.getSystemService(VibratorManager::class.java)?.defaultVibrator else null

    /** One of the last three seconds. */
    fun countdown() {
        beep(ToneGenerator.TONE_PROP_BEEP, 120)
        buzz(longArrayOf(0, 70))
    }

    fun phaseStart(kind: PhaseKind) {
        when (kind) {
            PhaseKind.WORK -> {
                beep(ToneGenerator.TONE_PROP_BEEP2, 400)
                buzz(longArrayOf(0, 450))
            }
            PhaseKind.REST -> {
                beep(ToneGenerator.TONE_PROP_ACK, 300)
                buzz(longArrayOf(0, 150, 120, 150))
            }
            PhaseKind.GET_READY -> Unit
        }
    }

    fun finished() {
        beep(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 900)
        buzz(longArrayOf(0, 300, 150, 300, 150, 600))
    }

    fun release() {
        tone?.release()
        vibrator?.cancel()
    }

    private fun beep(type: Int, millis: Int) {
        runCatching { tone?.startTone(type, millis) }
    }

    private fun buzz(pattern: LongArray) {
        runCatching { vibrator?.vibrate(VibrationEffect.createWaveform(pattern, -1)) }
    }
}

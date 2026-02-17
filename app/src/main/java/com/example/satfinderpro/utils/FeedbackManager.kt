package com.example.satfinderpro.utils

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.media.ToneGenerator
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.os.Handler
import android.os.Looper

class FeedbackManager(private val context: Context) {

    private var soundPool: SoundPool? = null
    private var toneGenerator: ToneGenerator? = null
    private val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
        vibratorManager.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }

    private val handler = Handler(Looper.getMainLooper())
    private var lastBeepTime = 0L
    private var beepInterval = 1000L // Intervalle initial entre les bips

    init {
        initToneGenerator()
    }

    private fun initToneGenerator() {
        try {
            toneGenerator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Feedback basé sur la qualité d'alignement
     * 0-30%: Loin - vibrations longues, bips espacés
     * 30-60%: Moyen - vibrations moyennes, bips plus rapides  
     * 60-85%: Proche - courtes vibrations, bips rapides
     * 85-95%: Très proche - double bip, vibration pulsée
     * 95-100%: Aligné - son continu, vibration forte
     */
    fun updateAlignmentFeedback(quality: Float) {
        val currentTime = System.currentTimeMillis()

        when {
            quality >= 0.95f -> {
                // PARFAIT - Son de succès continu + vibration forte
                playPerfectAlignmentSound()
                playPerfectVibration()
            }
            quality >= 0.85f -> {
                // TRÈS PROCHE - Bips rapides doubles + vibration pulsée
                beepInterval = 200L
                if (currentTime - lastBeepTime > beepInterval) {
                    playDoubleBeep()
                    playPulseVibration()
                    lastBeepTime = currentTime
                }
            }
            quality >= 0.60f -> {
                // PROCHE - Bips rapides + courtes vibrations
                beepInterval = 400L
                if (currentTime - lastBeepTime > beepInterval) {
                    playFastBeep()
                    playShortVibration()
                    lastBeepTime = currentTime
                }
            }
            quality >= 0.30f -> {
                // MOYEN - Bips modérés + vibrations moyennes
                beepInterval = 700L
                if (currentTime - lastBeepTime > beepInterval) {
                    playMediumBeep()
                    playMediumVibration()
                    lastBeepTime = currentTime
                }
            }
            else -> {
                // LOIN - Bips espacés + vibrations longues
                beepInterval = 1200L
                if (currentTime - lastBeepTime > beepInterval) {
                    playSlowBeep()
                    playLongVibration()
                    lastBeepTime = currentTime
                }
            }
        }
    }

    private fun playPerfectAlignmentSound() {
        // Son de confirmation haute fréquence
        toneGenerator?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 500)
        handler.postDelayed({
            toneGenerator?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 300)
        }, 550)
        handler.postDelayed({
            toneGenerator?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 800)
        }, 900)
    }

    private fun playDoubleBeep() {
        toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 100)
        handler.postDelayed({
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 100)
        }, 150)
    }

    private fun playFastBeep() {
        toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 80)
    }

    private fun playMediumBeep() {
        toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 150)
    }

    private fun playSlowBeep() {
        toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 300)
    }

    private fun playPerfectVibration() {
        // Vibration forte en pattern de succès: court-long-court
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 100, 100, 300, 100, 500), -1))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(longArrayOf(0, 100, 100, 300, 100, 500), -1)
        }
    }

    private fun playPulseVibration() {
        // Double pulsation
        vibratePattern(longArrayOf(0, 60, 80, 60), -1)
    }

    private fun playShortVibration() {
        // Courte vibration
        vibratePattern(longArrayOf(0, 50), -1)
    }

    private fun playMediumVibration() {
        // Vibration moyenne
        vibratePattern(longArrayOf(0, 100), -1)
    }

    private fun playLongVibration() {
        // Vibration longue
        vibratePattern(longArrayOf(0, 200), -1)
    }

    fun playAlignmentSuccess() {
        playPerfectAlignmentSound()
        playPerfectVibration()
    }

    fun playGettingCloser() {
        toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 50)
    }

    private fun vibratePattern(pattern: LongArray, repeat: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, repeat))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(pattern, repeat)
        }
    }

    fun release() {
        toneGenerator?.release()
        soundPool?.release()
        soundPool = null
    }
}

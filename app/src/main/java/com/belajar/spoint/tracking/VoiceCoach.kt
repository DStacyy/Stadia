package com.belajar.spoint.tracking

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.belajar.spoint.data.Formatters
import com.belajar.spoint.model.AppLanguage
import com.belajar.spoint.model.KmSplit
import com.belajar.spoint.model.SportType
import java.util.Locale
import kotlin.math.roundToInt

class VoiceCoach(context: Context) {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var tts: TextToSpeech? = null
    private var isReady = false
    private var focusRequest: AudioFocusRequest? = null

    init {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                isReady = true
                tts?.setPitch(1.0f)
                tts?.setSpeechRate(1.05f)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        abandonFocus()
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        abandonFocus()
                    }
                })
            }
        }
    }

    fun prewarmLanguage(lang: AppLanguage) {
        val engine = tts ?: return
        if (!isReady) return
        val locale = when (lang) {
            AppLanguage.INDONESIAN -> Locale.forLanguageTag("id-ID")
            AppLanguage.ENGLISH -> Locale.US
        }
        val res = engine.setLanguage(locale)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.language = Locale.US
        }
    }

    fun speakCountdownNumber(number: Int, lang: AppLanguage, enabled: Boolean) {
        if (!enabled) return
        speak(number.toString(), lang, TextToSpeech.QUEUE_FLUSH)
    }

    fun speakStart(sportType: SportType, lang: AppLanguage, enabled: Boolean) {
        if (!enabled) return
        val text = when (lang) {
            AppLanguage.INDONESIAN -> "Mulai ${sportType.label(lang).lowercase()}!"
            AppLanguage.ENGLISH -> "Start ${sportType.label(lang).lowercase()}!"
        }
        speak(text, lang, TextToSpeech.QUEUE_FLUSH)
    }

    fun speakAutoPause(lang: AppLanguage, enabled: Boolean) {
        if (!enabled) return
        val text = when (lang) {
            AppLanguage.INDONESIAN -> "Sesi dijeda otomatis."
            AppLanguage.ENGLISH -> "Workout auto-paused."
        }
        speak(text, lang, TextToSpeech.QUEUE_FLUSH)
    }

    fun speakAutoResume(lang: AppLanguage, enabled: Boolean) {
        if (!enabled) return
        val text = when (lang) {
            AppLanguage.INDONESIAN -> "Melanjutkan sesi."
            AppLanguage.ENGLISH -> "Resuming workout."
        }
        speak(text, lang, TextToSpeech.QUEUE_FLUSH)
    }

    fun speakKmSplit(
        split: KmSplit,
        maxSpeedKmh: Double,
        sportType: SportType,
        lang: AppLanguage,
        enabled: Boolean
    ) {
        if (!enabled) return
        val peakRounded = maxSpeedKmh.roundToInt().coerceAtLeast(1)
        val text = when (lang) {
            AppLanguage.INDONESIAN -> {
                if (sportType == SportType.CYCLING) {
                    val avg = Formatters.formatSpeedKmh(split.avgSpeedKmh).replace('.', ',')
                    "Kilometer ke ${split.kmIndex} tercapai. Kecepatan rata-rata $avg kilometer per jam, puncak $peakRounded kilometer per jam. Teruskan!"
                } else {
                    val mins = split.paceSecondsPerKm / 60
                    val secs = split.paceSecondsPerKm % 60
                    val pacePart = if (secs > 0) "$mins menit $secs detik" else "$mins menit"
                    "Kilometer ke ${split.kmIndex} tercapai. Pace rata-rata $pacePart per kilometer, kecepatan puncak $peakRounded kilometer per jam. Teruskan!"
                }
            }
            AppLanguage.ENGLISH -> {
                if (sportType == SportType.CYCLING) {
                    val avg = String.format(Locale.US, "%.1f", split.avgSpeedKmh)
                    "Kilometer ${split.kmIndex} reached. Average speed $avg kilometers per hour, max speed $peakRounded. Keep it up!"
                } else {
                    val mins = split.paceSecondsPerKm / 60
                    val secs = split.paceSecondsPerKm % 60
                    val pacePart = if (secs > 0) "$mins minutes $secs seconds" else "$mins minutes"
                    "Kilometer ${split.kmIndex} reached. Average pace $pacePart per kilometer, max speed $peakRounded kilometers per hour. Keep it up!"
                }
            }
        }
        speak(text, lang, TextToSpeech.QUEUE_ADD)
    }

    private fun speak(text: String, lang: AppLanguage, queueMode: Int) {
        val engine = tts ?: return
        if (!isReady) return

        val locale = when (lang) {
            AppLanguage.INDONESIAN -> Locale.forLanguageTag("id-ID")
            AppLanguage.ENGLISH -> Locale.US
        }
        val res = engine.setLanguage(locale)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.language = Locale.US
        }

        requestDuckFocus()
        val params = Bundle()
        engine.speak(text, queueMode, params, "spoint_${System.currentTimeMillis()}")
    }

    private fun requestDuckFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(attrs)
                .build()
            focusRequest = req
            audioManager.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                null,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
            )
        }
    }

    private fun abandonFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(null)
        }
    }

    fun shutdown() {
        abandonFocus()
        tts?.stop()
        tts?.shutdown()
        tts = null
        isReady = false
    }
}

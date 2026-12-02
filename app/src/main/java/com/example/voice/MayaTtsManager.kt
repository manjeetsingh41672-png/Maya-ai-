package com.example.voice

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

data class TtsVoiceOption(
    val name: String,
    val label: String,
    val localeTag: String,
    val isFemaleLikely: Boolean
)

class MayaTtsManager(context: Context) {

    companion object {
        private const val TAG = "MayaTtsManager"
    }

    private var tts: TextToSpeech? = null
    private var onCompleteCallback: (() -> Unit)? = null

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<TtsVoiceOption>>(emptyList())
    val availableVoices: StateFlow<List<TtsVoiceOption>> = _availableVoices.asStateFlow()

    private val _activeVoiceName = MutableStateFlow("")
    val activeVoiceName: StateFlow<String> = _activeVoiceName.asStateFlow()

    private val _statusMessage = MutableStateFlow("Initializing Hindi TTS engine...")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                configureEngine()
            } else {
                _isReady.value = false
                _statusMessage.value = "TTS initialization failed (code $status)."
                Log.e(TAG, "TTS init failed: $status")
            }
        }
    }

    private fun configureEngine() {
        val engine = tts ?: return
        val hindiLocale = Locale("hi", "IN")
        val langResult = engine.setLanguage(hindiLocale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale("en", "IN"))
            _statusMessage.value = "Hindi TTS pack missing on device; using fallback Indian English locale."
        } else {
            _statusMessage.value = "Hindi (hi-IN) TTS engine ready."
        }

        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _isSpeaking.value = true
            }

            override fun onDone(utteranceId: String?) {
                _isSpeaking.value = false
                onCompleteCallback?.invoke()
                onCompleteCallback = null
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _isSpeaking.value = false
                onCompleteCallback = null
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                _isSpeaking.value = false
                onCompleteCallback = null
                Log.e(TAG, "TTS utterance error: $errorCode")
            }
        })

        refreshVoices()
        _isReady.value = true
    }

    fun refreshVoices() {
        val engine = tts ?: return
        val voices = runCatching { engine.voices?.toList().orEmpty() }.getOrDefault(emptyList())
        val hindiAndIndianVoices = voices
            .filter { v ->
                val lang = v.locale.language.lowercase()
                val country = v.locale.country.uppercase()
                lang == "hi" || (lang == "en" && country == "IN")
            }
            .sortedWith(
                compareByDescending<Voice> { it.locale.language == "hi" }
                    .thenByDescending { isLikelyFemaleHindiVoice(it) }
                    .thenBy { it.isNetworkConnectionRequired }
            )

        val options = hindiAndIndianVoices.map { voice ->
            val female = isLikelyFemaleHindiVoice(voice)
            val netTag = if (voice.isNetworkConnectionRequired) "HD Network" else "Offline"
            val tag = if (female) "Female • $netTag" else netTag
            TtsVoiceOption(
                name = voice.name,
                label = "${voice.locale.displayLanguage} (${voice.locale.country}) • $tag",
                localeTag = voice.locale.toLanguageTag(),
                isFemaleLikely = female
            )
        }
        _availableVoices.value = options

        // Select best natural female Hindi voice automatically if none selected yet
        val bestFemaleHindi = hindiAndIndianVoices.firstOrNull {
            it.locale.language == "hi" && isLikelyFemaleHindiVoice(it)
        } ?: hindiAndIndianVoices.firstOrNull { it.locale.language == "hi" }
            ?: hindiAndIndianVoices.firstOrNull()

        if (bestFemaleHindi != null && _activeVoiceName.value.isBlank()) {
            engine.voice = bestFemaleHindi
            _activeVoiceName.value = bestFemaleHindi.name
        }
    }

    fun selectVoiceByName(voiceName: String) {
        if (voiceName.isBlank()) return
        val engine = tts ?: return
        val match = runCatching { engine.voices?.firstOrNull { it.name == voiceName } }.getOrNull()
        if (match != null) {
            engine.voice = match
            _activeVoiceName.value = match.name
        }
    }

    fun speak(
        text: String,
        speechRate: Float = 1.0f,
        pitch: Float = 1.05f,
        onDone: (() -> Unit)? = null
    ) {
        val engine = tts ?: return
        if (!_isReady.value || text.isBlank()) {
            onDone?.invoke()
            return
        }
        val cleanText = text
            .replace("*", "")
            .replace("#", "")
            .replace("`", "")
            .trim()
        onCompleteCallback = onDone
        engine.setSpeechRate(speechRate.coerceIn(0.6f, 1.6f))
        engine.setPitch(pitch.coerceIn(0.7f, 1.4f))
        val utteranceId = UUID.randomUUID().toString()
        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
        }
        _isSpeaking.value = true
        engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
    }

    fun stop() {
        onCompleteCallback = null
        _isSpeaking.value = false
        tts?.stop()
    }

    fun shutdown() {
        onCompleteCallback = null
        _isSpeaking.value = false
        tts?.stop()
        tts?.shutdown()
        tts = null
    }

    private fun isLikelyFemaleHindiVoice(voice: Voice): Boolean {
        val n = voice.name.lowercase()
        val features = voice.features?.joinToString(" ")?.lowercase().orEmpty()
        if (n.contains("female") || features.contains("female")) return true
        // Standard Google TTS Hindi female voice IDs (hia, hic, hid, hif)
        return n.contains("hi-in-x-hia") ||
            n.contains("hi-in-x-hic") ||
            n.contains("hi-in-x-hid") ||
            n.contains("hi-in-x-hif") ||
            n.contains("hin-ind")
    }
}

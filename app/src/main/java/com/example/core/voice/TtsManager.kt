package com.example.core.voice

import android.content.Context
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.example.core.localization.AppLanguage
import com.example.core.localization.ConversationLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

enum class TtsSpeakResult {
    STARTED,
    NOT_READY,
    UNAVAILABLE,
    MISSING_LANGUAGE,
    ERROR
}

enum class TtsLanguageSupport {
    UNKNOWN,
    AVAILABLE,
    MISSING_DATA,
    NOT_SUPPORTED
}

data class TtsState(
    val isReady: Boolean = false,
    val isUnavailable: Boolean = false,
    val isSpeaking: Boolean = false,
    val speakingMessageId: Long? = null,
    val missingLanguage: AppLanguage? = null,
    val missingConversationLanguage: ConversationLanguage? = null,
    val lastErrorCode: Int? = null,
    val engineName: String? = null,
    val selectedVoiceName: String? = null,
    val selectedVoiceLocale: String? = null,
    val activeLanguage: ConversationLanguage = ConversationLanguage.ENGLISH_UK,
    val languageSupportMap: Map<String, TtsLanguageSupport> = emptyMap()
)

class TtsManager(context: Context) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext

    private val _state = MutableStateFlow(TtsState())
    val state: StateFlow<TtsState> = _state.asStateFlow()

    private var tts: TextToSpeech? = createEngine()

    private var currentLanguage: ConversationLanguage = ConversationLanguage.ENGLISH_UK
    private var currentRate: Float = 0.96f
    private var currentPitch: Float = 0.90f
    private var onNaturalDoneCallback: (() -> Unit)? = null
    private var activeUtteranceId: String? = null

    private fun createEngine(): TextToSpeech? {
        return try {
            TextToSpeech(appContext, this)
        } catch (_: Exception) {
            _state.value = TtsState(isReady = false, isUnavailable = true)
            null
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val engine = tts ?: return
            try {
                engine.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
            } catch (_: Exception) {
            }

            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    val msgId = utteranceId?.removePrefix("msg_")?.toLongOrNull()
                    _state.value = _state.value.copy(
                        isSpeaking = true,
                        speakingMessageId = msgId,
                        lastErrorCode = null
                    )
                }

                override fun onDone(utteranceId: String?) {
                    val shouldCallback = utteranceId != null && utteranceId == activeUtteranceId
                    val cb = if (shouldCallback) onNaturalDoneCallback else null
                    onNaturalDoneCallback = null
                    activeUtteranceId = null
                    _state.value = _state.value.copy(
                        isSpeaking = false,
                        speakingMessageId = null
                    )
                    cb?.invoke()
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    onNaturalDoneCallback = null
                    activeUtteranceId = null
                    _state.value = _state.value.copy(
                        isSpeaking = false,
                        speakingMessageId = null,
                        lastErrorCode = TextToSpeech.ERROR
                    )
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    onNaturalDoneCallback = null
                    activeUtteranceId = null
                    _state.value = _state.value.copy(
                        isSpeaking = false,
                        speakingMessageId = null,
                        lastErrorCode = errorCode
                    )
                }

                override fun onStop(utteranceId: String?, interrupted: Boolean) {
                    // Never trigger continuous-mode auto-listen on manual interruption
                    onNaturalDoneCallback = null
                    activeUtteranceId = null
                    _state.value = _state.value.copy(
                        isSpeaking = false,
                        speakingMessageId = null
                    )
                }
            })

            val activeEngine = try {
                engine.defaultEngine
            } catch (_: Exception) {
                null
            }

            val supportMap = probeAllLanguageSupport(engine)
            _state.value = _state.value.copy(
                isReady = true,
                isUnavailable = false,
                lastErrorCode = null,
                engineName = activeEngine,
                languageSupportMap = supportMap
            )
            applyVoiceConfig(currentLanguage, currentRate, currentPitch)
        } else {
            _state.value = TtsState(isReady = false, isUnavailable = true, lastErrorCode = status)
        }
    }

    private fun probeAllLanguageSupport(engine: TextToSpeech): Map<String, TtsLanguageSupport> {
        val map = mutableMapOf<String, TtsLanguageSupport>()
        for (lang in ConversationLanguage.entries) {
            if (lang == ConversationLanguage.AUTO) continue
            map[lang.code] = try {
                when (engine.isLanguageAvailable(lang.toLocale())) {
                    TextToSpeech.LANG_AVAILABLE,
                    TextToSpeech.LANG_COUNTRY_AVAILABLE,
                    TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE -> TtsLanguageSupport.AVAILABLE
                    TextToSpeech.LANG_MISSING_DATA -> TtsLanguageSupport.MISSING_DATA
                    TextToSpeech.LANG_NOT_SUPPORTED -> TtsLanguageSupport.NOT_SUPPORTED
                    else -> TtsLanguageSupport.UNKNOWN
                }
            } catch (_: Exception) {
                TtsLanguageSupport.UNKNOWN
            }
        }
        return map
    }

    fun checkLanguageSupport(language: ConversationLanguage): TtsLanguageSupport {
        if (language == ConversationLanguage.AUTO) return TtsLanguageSupport.AVAILABLE
        return _state.value.languageSupportMap[language.code] ?: TtsLanguageSupport.UNKNOWN
    }

    fun refresh(language: AppLanguage, rate: Float, pitch: Float) {
        val convLang = if (language == AppLanguage.RUSSIAN) ConversationLanguage.RUSSIAN else ConversationLanguage.ENGLISH_UK
        refresh(convLang, rate, pitch)
    }

    fun refresh(language: ConversationLanguage, rate: Float, pitch: Float) {
        val resolved = if (language == ConversationLanguage.AUTO) ConversationLanguage.ENGLISH_UK else language
        currentLanguage = resolved
        currentRate = rate.coerceIn(0.6f, 1.5f)
        currentPitch = pitch.coerceIn(0.6f, 1.4f)

        val engine = tts
        if (engine == null || _state.value.isUnavailable) {
            try {
                engine?.stop()
                engine?.shutdown()
            } catch (_: Exception) {
            }
            _state.value = TtsState(isReady = false, isUnavailable = false)
            tts = createEngine()
        } else if (_state.value.isReady) {
            val activeEngine = try {
                engine.defaultEngine
            } catch (_: Exception) {
                _state.value.engineName
            }
            _state.value = _state.value.copy(
                engineName = activeEngine,
                languageSupportMap = probeAllLanguageSupport(engine)
            )
            applyVoiceConfig(resolved, rate, pitch)
        }
    }

    fun applyVoiceConfig(language: AppLanguage, rate: Float, pitch: Float): AppLanguage? {
        val convLang = if (language == AppLanguage.RUSSIAN) ConversationLanguage.RUSSIAN else ConversationLanguage.ENGLISH_UK
        val missing = applyVoiceConfig(convLang, rate, pitch)
        return if (missing != null) language else null
    }

    fun applyVoiceConfig(
        language: ConversationLanguage,
        rate: Float,
        pitch: Float
    ): ConversationLanguage? {
        val resolved = if (language == ConversationLanguage.AUTO) ConversationLanguage.ENGLISH_UK else language
        currentLanguage = resolved
        currentRate = rate.coerceIn(0.6f, 1.5f)
        currentPitch = pitch.coerceIn(0.6f, 1.4f)
        val engine = tts ?: return resolved
        if (!_state.value.isReady) return null

        val targetLocale = resolved.toLocale()
        var langResult = try {
            engine.setLanguage(targetLocale)
        } catch (_: Exception) {
            TextToSpeech.LANG_NOT_SUPPORTED
        }

        // If en-GB is unavailable on a device, honestly fall back to en-US if installed
        var activeLocale = targetLocale
        if (resolved == ConversationLanguage.ENGLISH_UK &&
            (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED)
        ) {
            val usFallback = Locale.US
            val usResult = try {
                engine.setLanguage(usFallback)
            } catch (_: Exception) {
                TextToSpeech.LANG_NOT_SUPPORTED
            }
            if (usResult != TextToSpeech.LANG_MISSING_DATA && usResult != TextToSpeech.LANG_NOT_SUPPORTED) {
                langResult = usResult
                activeLocale = usFallback
            }
        }

        val missingConv = if (langResult == TextToSpeech.LANG_MISSING_DATA ||
            langResult == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            resolved
        } else {
            null
        }

        val selectedVoice = if (missingConv == null) {
            selectBestJarvisVoice(engine, activeLocale)
        } else {
            null
        }

        try {
            engine.setSpeechRate(currentRate)
            engine.setPitch(currentPitch)
        } catch (_: Exception) {
        }

        val legacyMissing = when (missingConv) {
            ConversationLanguage.RUSSIAN -> AppLanguage.RUSSIAN
            ConversationLanguage.ENGLISH_UK, ConversationLanguage.ENGLISH_US -> AppLanguage.ENGLISH
            else -> null
        }

        _state.value = _state.value.copy(
            missingLanguage = legacyMissing,
            missingConversationLanguage = missingConv,
            activeLanguage = resolved,
            selectedVoiceName = selectedVoice?.name,
            selectedVoiceLocale = selectedVoice?.locale?.toLanguageTag() ?: activeLocale.toLanguageTag()
        )
        return missingConv
    }

    /**
     * Selects the highest-quality, most JARVIS-like voice available on the device.
     * For English, strongly prefers British (en-GB) male voices.
     */
    private fun selectBestJarvisVoice(engine: TextToSpeech, targetLocale: Locale): Voice? {
        return try {
            val voices = engine.voices ?: return null
            val langPrefix = targetLocale.language.lowercase(Locale.ROOT)
            val matching = voices.filter { voice ->
                voice.locale?.language?.lowercase(Locale.ROOT) == langPrefix
            }
            if (matching.isEmpty()) return null

            val maleHints = listOf("male", "-rjs", "-gbd", "-gbb", "-iol", "-iom", "-tpd", "dmitry", "yuri", "pavel", "daniel", "arthur", "oliver", "george", "rjs")
            val femaleHints = listOf("female", "-sfg", "-tpf", "-gba", "-gbc", "-rjc", "milena", "katya", "kate", "serena", "martha", "amy", "emma", "libby")

            val best = matching.maxByOrNull { voice ->
                val nameLower = voice.name.lowercase(Locale.ROOT)
                val country = voice.locale?.country.orEmpty()
                val britishBonus = if (langPrefix == "en" && country.equals("GB", ignoreCase = true)) 180 else 0
                val countryBonus = if (country.equals(targetLocale.country, ignoreCase = true)) 100 else 0
                val maleBonus = when {
                    maleHints.any { it in nameLower } -> 75
                    femaleHints.any { it in nameLower } -> -45
                    else -> 0
                }
                val offlineBonus = if (!voice.isNetworkConnectionRequired) 40 else 10
                val qualityScore = voice.quality
                britishBonus + countryBonus + maleBonus + offlineBonus + qualityScore
            }
            if (best != null) {
                engine.voice = best
            }
            best
        } catch (_: Exception) {
            null
        }
    }

    fun speak(
        text: String,
        language: AppLanguage,
        rate: Float,
        pitch: Float,
        messageId: Long? = null,
        onDone: (() -> Unit)? = null
    ): TtsSpeakResult {
        val convLang = if (language == AppLanguage.RUSSIAN) ConversationLanguage.RUSSIAN else ConversationLanguage.ENGLISH_UK
        return speak(
            text = text,
            language = convLang,
            rate = rate,
            pitch = pitch,
            messageId = messageId,
            onDone = onDone
        )
    }

    fun speak(
        text: String,
        language: ConversationLanguage,
        rate: Float,
        pitch: Float,
        messageId: Long? = null,
        onDone: (() -> Unit)? = null
    ): TtsSpeakResult {
        if (_state.value.isUnavailable) return TtsSpeakResult.UNAVAILABLE
        val engine = tts ?: return TtsSpeakResult.UNAVAILABLE
        if (!_state.value.isReady) return TtsSpeakResult.NOT_READY

        val cleanText = sanitizeForSpeech(text, language)
        if (cleanText.isEmpty()) return TtsSpeakResult.ERROR

        val missing = applyVoiceConfig(language, rate, pitch)
        if (missing != null) {
            return TtsSpeakResult.MISSING_LANGUAGE
        }

        val utteranceId = if (messageId != null) "msg_$messageId" else "sys_${UUID.randomUUID()}"
        activeUtteranceId = utteranceId
        onNaturalDoneCallback = onDone

        val result = try {
            engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        } catch (_: Exception) {
            TextToSpeech.ERROR
        }

        return if (result == TextToSpeech.SUCCESS) {
            _state.value = _state.value.copy(lastErrorCode = null)
            TtsSpeakResult.STARTED
        } else {
            activeUtteranceId = null
            onNaturalDoneCallback = null
            _state.value = _state.value.copy(
                isSpeaking = false,
                speakingMessageId = null,
                lastErrorCode = result
            )
            TtsSpeakResult.ERROR
        }
    }

    private fun sanitizeForSpeech(raw: String, language: ConversationLanguage): String {
        val jarvisPronunciation = when (language) {
            ConversationLanguage.RUSSIAN, ConversationLanguage.TAJIK, ConversationLanguage.UZBEK -> "Джарвис"
            else -> "Jarvis"
        }
        return raw
            .replace(Regex("```[\\s\\S]*?```"), " ")
            .replace("J.A.R.V.I.S.", jarvisPronunciation)
            .replace(Regex("\\*\\*|__"), "")
            .replace(Regex("`+"), "")
            .replace(Regex("^[#>*•\\-]+\\s*", RegexOption.MULTILINE), "")
            .replace(Regex("\\[([^\\]]+)]\\([^)]+\\)"), "$1")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun stop() {
        onNaturalDoneCallback = null
        activeUtteranceId = null
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        _state.value = _state.value.copy(isSpeaking = false, speakingMessageId = null)
    }

    fun shutdown() {
        onNaturalDoneCallback = null
        activeUtteranceId = null
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
    }
}

package com.example.core.localization

import java.util.Locale

/**
 * Supported conversation, speech recognition, and TTS languages.
 * The Gemini brain can understand and respond in many additional languages as well;
 * this list provides quick selection, accurate script detection, and honest device TTS status.
 */
enum class ConversationLanguage(
    val code: String,
    val bcp47: String,
    val displayName: String,
    val nativeName: String,
    val shortCode: String
) {
    AUTO("auto", "en-GB", "Auto-Detect", "Auto", "AUTO"),
    ENGLISH_UK("en-GB", "en-GB", "English (UK)", "English (UK)", "EN"),
    ENGLISH_US("en-US", "en-US", "English (US)", "English (US)", "US"),
    RUSSIAN("ru", "ru-RU", "Russian", "Русский", "RU"),
    TAJIK("tg", "tg-TJ", "Tajik", "Тоҷикӣ", "TG"),
    UZBEK("uz", "uz-UZ", "Uzbek", "Oʻzbekcha", "UZ"),
    ARABIC("ar", "ar-SA", "Arabic", "العربية", "AR"),
    CHINESE("zh", "zh-CN", "Chinese", "中文", "ZH"),
    HINDI("hi", "hi-IN", "Hindi", "हिन्दी", "HI"),
    SPANISH("es", "es-ES", "Spanish", "Español", "ES"),
    FRENCH("fr", "fr-FR", "French", "Français", "FR"),
    GERMAN("de", "de-DE", "German", "Deutsch", "DE"),
    JAPANESE("ja", "ja-JP", "Japanese", "日本語", "JA");

    fun toLocale(): Locale = Locale.forLanguageTag(bcp47)

    fun toUiLanguage(): AppLanguage = when (this) {
        RUSSIAN -> AppLanguage.RUSSIAN
        else -> AppLanguage.ENGLISH
    }

    companion object {
        val selectableLanguages: List<ConversationLanguage> = entries

        fun fromCode(code: String?): ConversationLanguage {
            if (code.isNullOrBlank()) return AUTO
            val normalized = code.trim()
            return entries.firstOrNull {
                it.code.equals(normalized, ignoreCase = true) ||
                    it.bcp47.equals(normalized, ignoreCase = true)
            } ?: when (normalized.lowercase(Locale.ROOT)) {
                "en" -> ENGLISH_UK
                "ru-ru" -> RUSSIAN
                else -> AUTO
            }
        }
    }
}

/**
 * Lightweight, zero-latency multilingual helper for detecting the user's language
 * from Unicode scripts and distinctive diacritics/keywords, plus resolving speech
 * recognition and TTS locale tags honestly.
 */
object MultilingualManager {

    private val tajikSpecificChars = setOf('ғ', 'ӣ', 'қ', 'ӯ', 'ҳ', 'ҷ', 'Ғ', 'Ӣ', 'Қ', 'Ӯ', 'Ҳ', 'Ҷ')
    private val uzbekCyrillicOnlyChars = setOf('ў', 'Ў')
    private val russianOnlyChars = setOf('ы', 'Ы', 'э', 'Э', 'щ', 'Щ')

    private val uzbekLatinMarkers = listOf(
        "o'", "g'", "oʻ", "gʻ", "o`", "g`", "o’", "g’",
        "salom", "qanday", "rahmat", "mening", "nima", "qayer", "yaxshi", "kerak", "vaqt", "iltimos"
    )
    private val tajikMarkers = listOf(
        "салом", "раҳмат", "чӣ", "чаро", "куҷо", "шумо", "ман ", "хуб", "метавонед", "лутфан", "дар бораи"
    )
    private val spanishMarkers = listOf(
        "¿", "¡", "ñ", "hola", "gracias", "cómo", "qué", "puedes", "por favor", "buenos días", "necesito", "ayuda"
    )
    private val frenchMarkers = listOf(
        "bonjour", "merci", "s'il vous plaît", "comment", "pouvez", "très", "avec", "pourquoi", "suis", "est-ce"
    )
    private val germanMarkers = listOf(
        "ß", "hallo", "danke", "bitte", "kannst", "wie ", "ich ", "nicht", "warum", "guten tag", "hilf"
    )

    /**
     * Detects the most likely language for [text], falling back to [fallback]
     * when the script is ambiguous (e.g., short Latin text or numbers).
     */
    fun detectLanguage(
        text: String,
        fallback: ConversationLanguage = ConversationLanguage.ENGLISH_UK
    ): ConversationLanguage {
        val sample = text.trim()
        if (sample.isEmpty()) return fallback

        var arabicCount = 0
        var devanagariCount = 0
        var hiraganaKatakanaCount = 0
        var cjkCount = 0
        var cyrillicCount = 0
        var latinCount = 0
        var hasTajikChar = false
        var hasUzbekCyrillicChar = false
        var hasRussianOnlyChar = false

        for (ch in sample) {
            val code = ch.code
            when {
                ch in tajikSpecificChars -> {
                    cyrillicCount++
                    hasTajikChar = true
                }
                ch in uzbekCyrillicOnlyChars -> {
                    cyrillicCount++
                    hasUzbekCyrillicChar = true
                }
                ch in russianOnlyChars -> {
                    cyrillicCount++
                    hasRussianOnlyChar = true
                }
                code in 0x0600..0x06FF || code in 0x0750..0x077F || code in 0x08A0..0x08FF -> arabicCount++
                code in 0x0900..0x097F -> devanagariCount++
                code in 0x3040..0x30FF || code in 0x31F0..0x31FF -> hiraganaKatakanaCount++
                code in 0x4E00..0x9FFF || code in 0x3400..0x4DBF -> cjkCount++
                code in 0x0400..0x04FF -> cyrillicCount++
                ch.isLetter() && code < 0x0250 -> latinCount++
            }
        }

        val lower = sample.lowercase(Locale.ROOT)

        return when {
            hiraganaKatakanaCount > 0 -> ConversationLanguage.JAPANESE
            arabicCount >= 2 && arabicCount >= latinCount -> ConversationLanguage.ARABIC
            devanagariCount >= 2 && devanagariCount >= latinCount -> ConversationLanguage.HINDI
            cjkCount >= 2 && cjkCount >= latinCount -> ConversationLanguage.CHINESE
            cyrillicCount >= 2 && cyrillicCount >= latinCount -> when {
                hasUzbekCyrillicChar -> ConversationLanguage.UZBEK
                hasTajikChar && !hasRussianOnlyChar -> ConversationLanguage.TAJIK
                tajikMarkers.any { lower.contains(it) } && !hasRussianOnlyChar -> ConversationLanguage.TAJIK
                else -> ConversationLanguage.RUSSIAN
            }
            latinCount > 0 -> when {
                uzbekLatinMarkers.any { lower.contains(it) } -> ConversationLanguage.UZBEK
                spanishMarkers.any { lower.contains(it) } -> ConversationLanguage.SPANISH
                frenchMarkers.any { lower.contains(it) } -> ConversationLanguage.FRENCH
                germanMarkers.any { lower.contains(it) } -> ConversationLanguage.GERMAN
                fallback != ConversationLanguage.AUTO -> fallback
                else -> ConversationLanguage.ENGLISH_UK
            }
            else -> if (fallback != ConversationLanguage.AUTO) fallback else ConversationLanguage.ENGLISH_UK
        }
    }

    /**
     * Resolves which language should be used for speech recognition.
     * In AUTO mode, defaults to the active UI language locale (en-GB for English, ru-RU for Russian).
     */
    fun resolveRecognitionBcp47(
        voicePreference: ConversationLanguage,
        uiLanguage: AppLanguage
    ): String {
        return when (voicePreference) {
            ConversationLanguage.AUTO -> if (uiLanguage == AppLanguage.RUSSIAN) "ru-RU" else "en-GB"
            else -> voicePreference.bcp47
        }
    }

    /**
     * Resolves the TTS language for speaking a specific message.
     * If the user explicitly picked a voice language, honors detection for multi-script replies
     * so switching languages mid-conversation automatically switches the speaking voice.
     */
    fun resolveTtsLanguage(
        text: String,
        messageLangCode: String?,
        voicePreference: ConversationLanguage,
        uiLanguage: AppLanguage
    ): ConversationLanguage {
        val detected = detectLanguage(
            text = text,
            fallback = when {
                !messageLangCode.isNullOrBlank() && messageLangCode != "auto" ->
                    ConversationLanguage.fromCode(messageLangCode)
                voicePreference != ConversationLanguage.AUTO -> voicePreference
                uiLanguage == AppLanguage.RUSSIAN -> ConversationLanguage.RUSSIAN
                else -> ConversationLanguage.ENGLISH_UK
            }
        )
        return if (detected == ConversationLanguage.AUTO) {
            if (uiLanguage == AppLanguage.RUSSIAN) ConversationLanguage.RUSSIAN else ConversationLanguage.ENGLISH_UK
        } else {
            detected
        }
    }

    /**
     * Maps a [ConversationLanguage] to a concise short code for compact UI badges.
     */
    fun shortLabelForCode(code: String?): String {
        return ConversationLanguage.fromCode(code).shortCode
    }
}

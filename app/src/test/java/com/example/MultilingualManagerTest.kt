package com.example

import com.example.core.localization.ConversationLanguage
import com.example.core.localization.MultilingualManager
import org.junit.Assert.assertEquals
import org.junit.Test

class MultilingualManagerTest {

    @Test
    fun detectLanguage_identifiesSupportedScriptsAndLanguages() {
        assertEquals(
            ConversationLanguage.RUSSIAN,
            MultilingualManager.detectLanguage("Привет, как дела?")
        )
        assertEquals(
            ConversationLanguage.TAJIK,
            MultilingualManager.detectLanguage("Салом, чӣ хел ҳастед? Раҳмат барои кӯмак.")
        )
        assertEquals(
            ConversationLanguage.UZBEK,
            MultilingualManager.detectLanguage("Salom, bugun ob-havo qanday? Oʻzbek tilida javob bering.")
        )
        assertEquals(
            ConversationLanguage.UZBEK,
            MultilingualManager.detectLanguage("Ўзбекистон ҳақида гапириб беринг")
        )
        assertEquals(
            ConversationLanguage.ARABIC,
            MultilingualManager.detectLanguage("مرحباً كيف حالك اليوم؟")
        )
        assertEquals(
            ConversationLanguage.CHINESE,
            MultilingualManager.detectLanguage("你好，请问今天有什么计划？")
        )
        assertEquals(
            ConversationLanguage.JAPANESE,
            MultilingualManager.detectLanguage("こんにちは、今日の天気を教えてください。")
        )
        assertEquals(
            ConversationLanguage.HINDI,
            MultilingualManager.detectLanguage("नमस्ते, आज आप कैसे हैं?")
        )
        assertEquals(
            ConversationLanguage.SPANISH,
            MultilingualManager.detectLanguage("Hola, ¿cómo puedes ayudarme hoy? Gracias.")
        )
        assertEquals(
            ConversationLanguage.FRENCH,
            MultilingualManager.detectLanguage("Bonjour, comment pouvez-vous m'aider ? Merci.")
        )
        assertEquals(
            ConversationLanguage.GERMAN,
            MultilingualManager.detectLanguage("Hallo, danke! Wie kannst du mir helfen?")
        )
        assertEquals(
            ConversationLanguage.ENGLISH_UK,
            MultilingualManager.detectLanguage("Explain quantum computing simply.")
        )
    }
}

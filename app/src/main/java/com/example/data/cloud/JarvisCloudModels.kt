package com.example.data.cloud

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class MemoryCategory(val id: String, val labelEn: String, val labelRu: String) {
    PREFERENCE("preference", "Preference", "Предпочтение"),
    PROFILE("profile", "Profile", "Профиль"),
    GOAL("goal", "Goal", "Цель"),
    NOTE("note", "Note", "Заметка");

    companion object {
        fun fromId(raw: String?): MemoryCategory =
            entries.firstOrNull { it.id == raw } ?: NOTE
    }
}

@Keep
@IgnoreExtraProperties
data class MemoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val content: String = "",
    val category: String = MemoryCategory.NOTE.id,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SyncedConversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val languageCode: String = "en-GB",
    val lastMessagePreview: String = "",
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SyncedMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val conversationId: String = "",
    val role: String = "user",
    val content: String = "",
    val languageCode: String = "en-GB",
    val voiceInput: Boolean = false,
    val engineId: String = "gemini_ai",
    @ServerTimestamp val createdAt: Timestamp? = null
)

/**
 * Lightweight client-side safety guard to prevent storing passwords, tokens,
 * API keys, or payment card numbers in JARVIS long-term memory.
 */
object MemorySafetyGuard {
    private val sensitiveKeywords = listOf(
        "password", "passcode", "пароль", "пин-код", "pin code",
        "api key", "apikey", "secret key", "private key", "access token",
        "bearer ", "cvv", "cvc", "seed phrase", "recovery phrase", "ssh-rsa", "aiza"
    )
    private val cardNumberRegex = Regex("\\b(?:\\d[ -]*?){13,19}\\b")

    fun looksSensitive(text: String): Boolean {
        val lower = text.lowercase()
        if (sensitiveKeywords.any { it in lower }) return true
        return cardNumberRegex.containsMatchIn(text)
    }
}

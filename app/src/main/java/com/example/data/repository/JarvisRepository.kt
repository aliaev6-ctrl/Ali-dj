package com.example.data.repository

import com.example.core.localization.AppLanguage
import com.example.data.local.ConversationEntity
import com.example.data.local.JarvisDao
import com.example.data.local.MessageEntity
import kotlinx.coroutines.flow.Flow

class JarvisRepository(private val dao: JarvisDao) {

    fun observeConversations(): Flow<List<ConversationEntity>> = dao.observeConversations()

    fun observeMessages(conversationId: Long): Flow<List<MessageEntity>> =
        dao.observeMessages(conversationId)

    suspend fun createConversation(
        title: String,
        language: AppLanguage
    ): Long {
        val now = System.currentTimeMillis()
        return dao.insertConversation(
            ConversationEntity(
                title = title,
                languageCode = language.code,
                createdAt = now,
                updatedAt = now,
                lastMessagePreview = "",
                messageCount = 0
            )
        )
    }

    suspend fun addMessage(
        conversationId: Long,
        isUser: Boolean,
        content: String,
        language: AppLanguage,
        isVoiceInput: Boolean = false,
        engineId: String = "gemini_ai"
    ): Long = addMessage(
        conversationId = conversationId,
        isUser = isUser,
        content = content,
        languageCode = language.code,
        isVoiceInput = isVoiceInput,
        engineId = engineId
    )

    suspend fun addMessage(
        conversationId: Long,
        isUser: Boolean,
        content: String,
        languageCode: String,
        isVoiceInput: Boolean = false,
        engineId: String = "gemini_ai"
    ): Long {
        val now = System.currentTimeMillis()
        val id = dao.insertMessage(
            MessageEntity(
                conversationId = conversationId,
                isUser = isUser,
                content = content,
                languageCode = languageCode,
                timestamp = now,
                isVoiceInput = isVoiceInput,
                engineId = engineId
            )
        )
        val count = dao.getMessageCount(conversationId)
        val existing = dao.getConversationById(conversationId)
        val updatedTitle = if (isUser && (existing == null || existing.messageCount == 0)) {
            content.trim().take(42).ifBlank { existing?.title ?: "Briefing" }
        } else {
            existing?.title ?: content.trim().take(42)
        }
        val preview = content.trim().replace("\n", " ").take(96)
        dao.updateConversationMetadata(
            conversationId = conversationId,
            title = updatedTitle,
            updatedAt = now,
            preview = preview,
            count = count
        )
        return id
    }

    suspend fun deleteConversation(conversationId: Long) {
        dao.deleteConversation(conversationId)
    }

    suspend fun clearAll() {
        dao.clearAllConversations()
    }
}

package com.example.core.ai

import com.example.core.localization.AppLanguage
import com.example.core.localization.ConversationLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

data class AiConversationTurn(
    val isUser: Boolean,
    val content: String
)

data class AiRequest(
    val prompt: String,
    val language: AppLanguage,
    val preferredConversationLanguage: ConversationLanguage = ConversationLanguage.AUTO,
    val history: List<AiConversationTurn>,
    val isVoiceInput: Boolean,
    val longTermMemories: List<String> = emptyList()
)

data class AiResponse(
    val text: String,
    val engineId: String,
    val isDemo: Boolean,
    val detectedLanguage: ConversationLanguage = ConversationLanguage.ENGLISH_UK,
    val modelUsed: String? = null
)

sealed interface AiStreamEvent {
    data class PartialText(val fullText: String) : AiStreamEvent
    data class Completed(val response: AiResponse) : AiStreamEvent
}

/**
 * Modular contract for JARVIS intelligence providers.
 * Supports both streaming and unary responses, multi-turn history, and multilingual mode.
 */
interface JarvisAiEngine {
    val engineId: String
    val displayName: String
    val isRemote: Boolean

    suspend fun generateReply(request: AiRequest): AiResponse

    fun streamReply(request: AiRequest): Flow<AiStreamEvent> = flow {
        emit(AiStreamEvent.Completed(generateReply(request)))
    }
}

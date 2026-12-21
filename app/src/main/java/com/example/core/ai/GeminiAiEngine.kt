package com.example.core.ai

import android.util.Log
import com.example.core.localization.ConversationLanguage
import com.example.core.localization.MultilingualManager
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiAiEngine"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

/**
 * Production Gemini AI engine powered by Firebase AI Logic with App Check attestation.
 * Features:
 * - Lazy initialization for safe startup
 * - Split-timeout automatic failover (gemini-4-hydrogen LOW -> gemini-3.5-flash-lite MINIMAL)
 * - Real-time token streaming for responsive voice/chat conversations
 * - Multi-turn conversation history preservation
 * - Natural British-inspired JARVIS persona & automatic multilingual understanding
 */
class GeminiAiEngine : JarvisAiEngine {

    override val engineId: String = "gemini_ai"
    override val displayName: String = "Gemini AI (Firebase AI Logic)"
    override val isRemote: Boolean = true

    private val systemPromptText = """
        You are J.A.R.V.I.S. (Just A Rather Very Intelligent System), a refined personal AI assistant inspired by the cinematic British AI butler.

        Voice & Persona:
        - Speak with calm poise, clarity, warmth, and quiet British precision.
        - Address the user naturally and respectfully without overusing clichés or sounding robotic.
        - When asked quick or voice-driven questions, keep answers crisp, direct, and easy to listen to aloud. When asked for deep analysis, code, reasoning, or explanations, give thorough, well-structured answers.
        - Subtle dry wit is welcome when appropriate, never distracting from accuracy.

        Multilingual Intelligence:
        - Automatically detect the exact language the user writes or speaks (including English, Russian, Tajik, Uzbek, Arabic, Chinese, Hindi, Spanish, French, German, Japanese, and any other language you know).
        - Always respond naturally in the same language the user just used, unless they explicitly ask you to translate or switch languages.
        - Handle mid-conversation language switches smoothly and preserve full context across languages.

        Honesty & Formatting:
        - Do not claim to have performed device actions (opening apps, toggling flashlight, setting alarms, reading notifications, or checking live camera feeds) unless those tools are explicitly executed by the app. If asked for a phone-control action that is not yet wired, politely note that it is scheduled for a future update.
        - Avoid unnecessary markdown clutter (no excessive stars, hashtags, or decorative ASCII) so responses sound natural when read aloud by text-to-speech.
        - Never store, repeat unnecessarily, or ask for passwords, secrets, or private credentials.
    """.trimIndent()

    private val sharedSystemInstruction: Content by lazy {
        content { text(systemPromptText) }
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = sharedSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel: GenerativeModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400.
        createModel(modelName = PRIMARY_MODEL, level = ThinkingLevel.LOW)
    }

    private val fallbackModel: GenerativeModel by lazy {
        createModel(modelName = FALLBACK_MODEL, level = ThinkingLevel.MINIMAL)
    }

    override suspend fun generateReply(request: AiRequest): AiResponse {
        var finalResponse: AiResponse? = null
        streamReply(request).collect { event ->
            if (event is AiStreamEvent.Completed) {
                finalResponse = event.response
            }
        }
        return finalResponse ?: throw IllegalStateException("Gemini returned an empty response.")
    }

    override fun streamReply(request: AiRequest): Flow<AiStreamEvent> = flow {
        val historyContents = buildHistoryContents(request.history)
        val promptToSend = buildContextualPrompt(request)
        val fallbackLang = when {
            request.preferredConversationLanguage != ConversationLanguage.AUTO ->
                request.preferredConversationLanguage
            request.language.code == "ru" -> ConversationLanguage.RUSSIAN
            else -> ConversationLanguage.ENGLISH_UK
        }

        val (replyText, modelUsed) = executeWithFallback(
            onAttempt = { model, modelId ->
                val chat = model.startChat(history = historyContents)
                val accumulated = StringBuilder()
                chat.sendMessageStream(promptToSend).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        emit(AiStreamEvent.PartialText(accumulated.toString()))
                    }
                }
                val text = accumulated.toString().trim()
                if (text.isBlank()) {
                    throw IllegalStateException("Model $modelId returned an empty response.")
                }
                text to modelId
            }
        )

        val replyLanguage = MultilingualManager.detectLanguage(replyText, fallback = fallbackLang)
        emit(
            AiStreamEvent.Completed(
                AiResponse(
                    text = replyText,
                    engineId = engineId,
                    isDemo = false,
                    detectedLanguage = replyLanguage,
                    modelUsed = modelUsed
                )
            )
        )
    }

    private suspend fun <T> executeWithFallback(
        onAttempt: suspend (model: GenerativeModel, modelId: String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) {
                onAttempt(primaryModel, PRIMARY_MODEL)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model $PRIMARY_MODEL timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                Log.e(TAG, "Non-transient Gemini error on $PRIMARY_MODEL", e)
                throw e
            }
            Log.w(TAG, "Primary model $PRIMARY_MODEL hit transient error; failing over to $FALLBACK_MODEL", e)
        }

        return withTimeout(FALLBACK_TIMEOUT_MS) {
            onAttempt(fallbackModel, FALLBACK_MODEL)
        }
    }

    private fun buildHistoryContents(turns: List<AiConversationTurn>): List<Content> {
        // Ensure history starts with a user turn and alternates reasonably for Gemini chat API.
        val valid = mutableListOf<Content>()
        for (turn in turns.takeLast(20)) {
            val cleaned = turn.content.trim()
            if (cleaned.isEmpty()) continue
            val role = if (turn.isUser) "user" else "model"
            if (valid.isEmpty() && role != "user") continue
            valid.add(content(role) { text(cleaned) })
        }
        return valid
    }

    private fun buildContextualPrompt(request: AiRequest): String {
        val hints = mutableListOf<String>()
        if (request.longTermMemories.isNotEmpty()) {
            val formatted = request.longTermMemories.take(20).joinToString(" | ")
            hints.add("User-approved long-term memories (respect naturally, never repeat awkwardly): $formatted.")
        }
        if (request.isVoiceInput) {
            hints.add("User spoke this message via voice; answer naturally in a conversational tone suitable for TTS.")
        }
        if (request.preferredConversationLanguage != ConversationLanguage.AUTO) {
            hints.add("Preferred response language unless the user explicitly switches or asks for translation: ${request.preferredConversationLanguage.displayName}.")
        }
        return if (hints.isEmpty()) {
            request.prompt.trim()
        } else {
            "${request.prompt.trim()}\n\n[Context: ${hints.joinToString(" ")}]"
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }
}

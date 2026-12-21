package com.example.ui

import android.app.Application
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ai.AiConversationTurn
import com.example.core.ai.AiEngineProvider
import com.example.core.ai.AiRequest
import com.example.core.ai.AiStreamEvent
import com.example.core.localization.AppLanguage
import com.example.core.localization.ConversationLanguage
import com.example.core.localization.MultilingualManager
import com.example.core.localization.stringsFor
import com.example.core.voice.SpeechManager
import com.example.core.voice.SpeechRecognitionState
import com.example.core.voice.TtsManager
import com.example.core.voice.TtsSpeakResult
import com.example.core.voice.TtsState
import com.example.core.voice.TtsSystemActions
import com.example.data.cloud.CloudSyncStatus
import com.example.data.cloud.JarvisCloudRepository
import com.example.data.cloud.MemoryCategory
import com.example.data.cloud.MemoryItem
import com.example.data.cloud.MemorySafetyGuard
import com.example.data.cloud.SyncedConversation
import com.example.data.cloud.formatFriendlyFirestoreError
import com.example.data.local.ConversationEntity
import com.example.data.local.JarvisDatabase
import com.example.data.local.MessageEntity
import com.example.data.repository.JarvisRepository
import com.example.data.settings.AiBackendMode
import com.example.data.settings.JarvisSettings
import com.example.data.settings.SettingsRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import kotlinx.coroutines.flow.first

private const val TAG = "JarvisViewModel"

enum class JarvisDestination {
    CORE,
    HISTORY,
    MEMORY,
    SETTINGS
}

enum class CoreVisualState {
    IDLE,
    LISTENING,
    PROCESSING,
    SPEAKING
}

sealed interface MemoryUiState {
    data object Loading : MemoryUiState
    data class Success(val items: List<MemoryItem>) : MemoryUiState
    data class Error(val message: String) : MemoryUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class JarvisViewModel(application: Application) : AndroidViewModel(application) {

    private val database = JarvisDatabase.getInstance(application)
    private val repository = JarvisRepository(database.jarvisDao())
    private val cloudRepository = JarvisCloudRepository(application)
    private val settingsRepository = SettingsRepository(application)
    private val engineProvider = AiEngineProvider(application)
    private val speechManager = SpeechManager(application)
    private val ttsManager = TtsManager(application)

    private val _showStartup = MutableStateFlow(true)
    val showStartup: StateFlow<Boolean> = _showStartup.asStateFlow()

    private val _destination = MutableStateFlow(JarvisDestination.CORE)
    val destination: StateFlow<JarvisDestination> = _destination.asStateFlow()

    private val _activeConversationId = MutableStateFlow<Long?>(null)
    val activeConversationId: StateFlow<Long?> = _activeConversationId.asStateFlow()

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    private val _streamingText = MutableStateFlow<String?>(null)
    val streamingText: StateFlow<String?> = _streamingText.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    private var lastFailedPrompt: String? = null
    private var lastFailedWasVoice: Boolean = false
    private var activeGenerationJob: Job? = null

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    val settings: StateFlow<JarvisSettings> = settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = JarvisSettings()
        )

    val speechState: StateFlow<SpeechRecognitionState> = speechManager.state
    val ttsState: StateFlow<TtsState> = ttsManager.state

    val conversations: StateFlow<List<ConversationEntity>> = repository.observeConversations()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _isSavingMemory = MutableStateFlow(false)
    val isSavingMemory: StateFlow<Boolean> = _isSavingMemory.asStateFlow()

    private val memoryRetryTrigger = MutableStateFlow(0)
    private val cloudRetryTrigger = MutableStateFlow(0)

    private val _cloudSyncStatus = MutableStateFlow<CloudSyncStatus>(CloudSyncStatus.Idle)
    val cloudSyncStatus: StateFlow<CloudSyncStatus> = _cloudSyncStatus.asStateFlow()

    private val _cloudConversationCount = MutableStateFlow(0)
    val cloudConversationCount: StateFlow<Int> = _cloudConversationCount.asStateFlow()

    val memoryState: StateFlow<MemoryUiState> = memoryRetryTrigger
        .flatMapLatest {
            if (Firebase.auth.currentUser?.uid.isNullOrBlank()) {
                flowOf<MemoryUiState>(
                    MemoryUiState.Error("Sign in with Google to access cloud memory.")
                )
            } else {
                cloudRepository.observeMemories()
                    .map<List<MemoryItem>, MemoryUiState> { MemoryUiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val isRu = settings.value.language == AppLanguage.RUSSIAN
                        emit(MemoryUiState.Error(formatFriendlyFirestoreError(error, isRu)))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = MemoryUiState.Loading
        )

    val activeMessages: StateFlow<List<MessageEntity>> = _activeConversationId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repository.observeMessages(id)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch {
            settings.collect { current ->
                val targetTtsLang = resolvePreferredTtsLanguage(current)
                ttsManager.applyVoiceConfig(
                    language = targetTtsLang,
                    rate = current.speechRate,
                    pitch = current.speechPitch
                )
                if (!current.cloudSyncEnabled) {
                    _cloudSyncStatus.value = CloudSyncStatus.Disabled
                } else if (_cloudSyncStatus.value is CloudSyncStatus.Disabled) {
                    _cloudSyncStatus.value = CloudSyncStatus.Idle
                }
            }
        }
        viewModelScope.launch {
            cloudRetryTrigger
                .flatMapLatest {
                    if (Firebase.auth.currentUser?.uid.isNullOrBlank()) {
                        flowOf(emptyList<SyncedConversation>())
                    } else {
                        cloudRepository.observeCloudConversations()
                            .catch { error ->
                                val firestoreError = generateSequence(error) { it.cause }
                                    .filterIsInstance<FirebaseFirestoreException>()
                                    .firstOrNull()
                                if (firestoreError == null && error is CancellationException) throw error
                                if (settings.value.cloudSyncEnabled) {
                                    val isRu = settings.value.language == AppLanguage.RUSSIAN
                                    _cloudSyncStatus.value = CloudSyncStatus.Error(
                                        formatFriendlyFirestoreError(error, isRu)
                                    )
                                }
                                emit(emptyList())
                            }
                    }
                }
                .collect { cloudList ->
                    _cloudConversationCount.value = cloudList.size
                    if (settings.value.cloudSyncEnabled &&
                        _cloudSyncStatus.value is CloudSyncStatus.Idle &&
                        cloudList.isNotEmpty()
                    ) {
                        _cloudSyncStatus.value = CloudSyncStatus.Synced(System.currentTimeMillis())
                    }
                }
        }
    }

    private fun resolvePreferredTtsLanguage(current: JarvisSettings): ConversationLanguage {
        return when (current.voiceLanguage) {
            ConversationLanguage.AUTO -> if (current.language == AppLanguage.RUSSIAN) {
                ConversationLanguage.RUSSIAN
            } else {
                ConversationLanguage.ENGLISH_UK
            }
            else -> current.voiceLanguage
        }
    }

    fun dismissStartup() {
        _showStartup.value = false
    }

    fun replayStartup() {
        ttsManager.stop()
        speechManager.cancel()
        cancelGeneration()
        _showStartup.value = true
    }

    fun navigateTo(destination: JarvisDestination) {
        if (destination != JarvisDestination.CORE && speechState.value.isListening) {
            speechManager.cancel()
        }
        _destination.value = destination
    }

    fun startNewSession() {
        cancelGeneration()
        ttsManager.stop()
        speechManager.cancel()
        _aiError.value = null
        lastFailedPrompt = null
        _activeConversationId.value = null
        _destination.value = JarvisDestination.CORE
    }

    fun openConversation(conversationId: Long) {
        cancelGeneration()
        ttsManager.stop()
        speechManager.cancel()
        _aiError.value = null
        lastFailedPrompt = null
        _activeConversationId.value = conversationId
        _destination.value = JarvisDestination.CORE
    }

    fun deleteConversation(conversationId: Long) {
        viewModelScope.launch {
            repository.deleteConversation(conversationId)
            if (_activeConversationId.value == conversationId) {
                _activeConversationId.value = null
            }
            if (settings.value.cloudSyncEnabled && Firebase.auth.currentUser != null) {
                _cloudSyncStatus.value = CloudSyncStatus.Syncing
                val result = cloudRepository.deleteCloudConversation(conversationId.toString())
                result.onSuccess {
                    _cloudSyncStatus.value = CloudSyncStatus.Synced(System.currentTimeMillis())
                }.onFailure { err ->
                    val isRu = settings.value.language == AppLanguage.RUSSIAN
                    _cloudSyncStatus.value = CloudSyncStatus.Error(
                        formatFriendlyFirestoreError(err, isRu)
                    )
                }
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAll()
            _activeConversationId.value = null
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            settingsRepository.setLanguage(language)
            val targetTts = if (settings.value.voiceLanguage == ConversationLanguage.AUTO) {
                if (language == AppLanguage.RUSSIAN) ConversationLanguage.RUSSIAN else ConversationLanguage.ENGLISH_UK
            } else {
                settings.value.voiceLanguage
            }
            ttsManager.applyVoiceConfig(targetTts, settings.value.speechRate, settings.value.speechPitch)
        }
    }

    fun setVoiceLanguage(language: ConversationLanguage) {
        viewModelScope.launch {
            settingsRepository.setVoiceLanguage(language)
            val target = if (language == ConversationLanguage.AUTO) {
                resolvePreferredTtsLanguage(settings.value)
            } else {
                language
            }
            ttsManager.applyVoiceConfig(target, settings.value.speechRate, settings.value.speechPitch)
        }
    }

    fun toggleLanguage() {
        val next = if (settings.value.language == AppLanguage.ENGLISH) {
            AppLanguage.RUSSIAN
        } else {
            AppLanguage.ENGLISH
        }
        setLanguage(next)
    }

    fun setAutoSpeak(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAutoSpeak(enabled)
            if (!enabled) ttsManager.stop()
        }
    }

    fun setContinuousVoiceMode(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setContinuousVoiceMode(enabled)
        }
    }

    fun setSpeechRate(rate: Float) {
        viewModelScope.launch {
            settingsRepository.setSpeechRate(rate)
        }
    }

    fun setSpeechPitch(pitch: Float) {
        viewModelScope.launch {
            settingsRepository.setSpeechPitch(pitch)
        }
    }

    fun setHapticFeedback(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setHapticFeedback(enabled)
        }
    }

    fun setEnhancedCoreGlow(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setEnhancedCoreGlow(enabled)
        }
    }

    fun setBackendMode(mode: AiBackendMode) {
        viewModelScope.launch {
            settingsRepository.setBackendMode(mode)
            _aiError.value = null
        }
    }

    fun setCloudSyncEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setCloudSyncEnabled(enabled)
            _cloudSyncStatus.value = if (enabled) {
                cloudRetryTrigger.value += 1
                CloudSyncStatus.Idle
            } else {
                CloudSyncStatus.Disabled
            }
        }
    }

    fun setUseLongTermMemory(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setUseLongTermMemory(enabled)
        }
    }

    fun retryMemorySync() {
        memoryRetryTrigger.value += 1
    }

    fun retryCloudSync() {
        if (!settings.value.cloudSyncEnabled) {
            _cloudSyncStatus.value = CloudSyncStatus.Disabled
            return
        }
        cloudRetryTrigger.value += 1
        syncLocalConversationsNow()
    }

    fun syncLocalConversationsNow() {
        val isRu = settings.value.language == AppLanguage.RUSSIAN
        if (!settings.value.cloudSyncEnabled) {
            emitToast(
                if (isRu) "Сначала включите синхронизацию диалогов."
                else "Enable cloud conversation sync first."
            )
            return
        }
        if (Firebase.auth.currentUser == null) {
            _cloudSyncStatus.value = CloudSyncStatus.Error(
                if (isRu) "Войдите через Google для синхронизации."
                else "Sign in with Google to sync conversations."
            )
            return
        }
        if (_cloudSyncStatus.value is CloudSyncStatus.Syncing) return

        viewModelScope.launch {
            _cloudSyncStatus.value = CloudSyncStatus.Syncing
            try {
                val localConversations = repository.observeConversations().first()
                var firstError: Throwable? = null
                for (conv in localConversations) {
                    val result = cloudRepository.syncConversationMessage(
                        conversationId = conv.id.toString(),
                        title = conv.title,
                        messagePreview = conv.lastMessagePreview,
                        messageCount = conv.messageCount,
                        isUser = true,
                        content = "",
                        languageCode = conv.languageCode,
                        voiceInput = false,
                        engineId = "room_sync"
                    )
                    if (result.isFailure && firstError == null) {
                        firstError = result.exceptionOrNull()
                    }
                }
                if (firstError != null) {
                    val friendly = formatFriendlyFirestoreError(firstError, isRu)
                    _cloudSyncStatus.value = CloudSyncStatus.Error(friendly)
                    emitToast(friendly)
                } else {
                    _cloudSyncStatus.value = CloudSyncStatus.Synced(System.currentTimeMillis())
                    emitToast(
                        if (isRu) "Синхронизация завершена (${localConversations.size})."
                        else "Cloud sync complete (${localConversations.size} sessions)."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val friendly = formatFriendlyFirestoreError(e, isRu)
                _cloudSyncStatus.value = CloudSyncStatus.Error(friendly)
                emitToast(friendly)
            }
        }
    }

    fun addMemory(content: String, category: MemoryCategory) {
        val clean = content.trim()
        val isRu = settings.value.language == AppLanguage.RUSSIAN
        if (clean.isEmpty()) {
            emitToast(if (isRu) "Введите текст памяти." else "Please enter a memory note.")
            return
        }
        if (clean.length > 500) {
            emitToast(if (isRu) "Максимум 500 символов." else "Memory must be 500 characters or fewer.")
            return
        }
        if (MemorySafetyGuard.looksSensitive(clean)) {
            emitToast(
                if (isRu) {
                    "Пароли, токены, API-ключи и номера карт нельзя сохранять в памяти."
                } else {
                    "Passwords, tokens, API keys, and card numbers cannot be stored in memory."
                }
            )
            return
        }
        if (_isSavingMemory.value) return
        viewModelScope.launch {
            _isSavingMemory.value = true
            try {
                val result = cloudRepository.addMemory(clean, category)
                result.onSuccess {
                    emitToast(if (isRu) "Сохранено в долгосрочной памяти." else "Saved to long-term memory.")
                }.onFailure { err ->
                    emitToast(formatFriendlyFirestoreError(err, isRu))
                }
            } finally {
                _isSavingMemory.value = false
            }
        }
    }

    fun updateMemory(memoryId: String, content: String, category: MemoryCategory) {
        val clean = content.trim()
        val isRu = settings.value.language == AppLanguage.RUSSIAN
        if (memoryId.isBlank()) return
        if (clean.isEmpty()) {
            emitToast(if (isRu) "Введите текст памяти." else "Please enter a memory note.")
            return
        }
        if (clean.length > 500) {
            emitToast(if (isRu) "Максимум 500 символов." else "Memory must be 500 characters or fewer.")
            return
        }
        if (MemorySafetyGuard.looksSensitive(clean)) {
            emitToast(
                if (isRu) {
                    "Пароли, токены, API-ключи и номера карт нельзя сохранять в памяти."
                } else {
                    "Passwords, tokens, API keys, and card numbers cannot be stored in memory."
                }
            )
            return
        }
        if (_isSavingMemory.value) return
        viewModelScope.launch {
            _isSavingMemory.value = true
            try {
                val result = cloudRepository.updateMemory(memoryId, clean, category)
                result.onSuccess {
                    emitToast(if (isRu) "Запись памяти обновлена." else "Memory entry updated.")
                }.onFailure { err ->
                    emitToast(formatFriendlyFirestoreError(err, isRu))
                }
            } finally {
                _isSavingMemory.value = false
            }
        }
    }

    fun deleteMemory(memoryId: String) {
        val isRu = settings.value.language == AppLanguage.RUSSIAN
        viewModelScope.launch {
            val result = cloudRepository.deleteMemory(memoryId)
            result.onSuccess {
                emitToast(if (isRu) "Запись удалена из памяти." else "Memory entry removed.")
            }.onFailure { err ->
                emitToast(formatFriendlyFirestoreError(err, isRu))
            }
        }
    }

    fun prepareForSignOut() {
        cancelGeneration()
        ttsManager.stop()
        speechManager.cancel()
    }

    fun refreshTts() {
        val current = settings.value
        ttsManager.refresh(
            language = resolvePreferredTtsLanguage(current),
            rate = current.speechRate,
            pitch = current.speechPitch
        )
    }

    fun testVoiceOutput() {
        val current = settings.value
        val targetLang = resolvePreferredTtsLanguage(current)
        val phrase = when (targetLang) {
            ConversationLanguage.RUSSIAN -> stringsFor(AppLanguage.RUSSIAN).testVoicePhrase
            ConversationLanguage.TAJIK -> "Салом. Санҷиши овозии Ҷарвис бомуваффақият анҷом ёфт."
            ConversationLanguage.UZBEK -> "Salom. Jarvis ovoz sintezi muvaffaqiyatli sozlandi."
            ConversationLanguage.ARABIC -> "مرحباً. اكتملت معايرة نظام الصوت لجارفيس بنجاح."
            ConversationLanguage.SPANISH -> "Buenos días. La calibración de voz de Jarvis se ha completado."
            ConversationLanguage.FRENCH -> "Bonjour. Le calibrage vocal de Jarvis est terminé."
            ConversationLanguage.GERMAN -> "Guten Tag. Die Sprachkalibrierung von Jarvis ist abgeschlossen."
            ConversationLanguage.CHINESE -> "您好。贾维斯语音校准已完成，系统运行正常。"
            ConversationLanguage.HINDI -> "नमस्कार। जार्विस वॉयस कैलिब्रेशन पूरा हो गया है।"
            ConversationLanguage.JAPANESE -> "こんにちは。ジャービスの音声キャリブレーションが完了しました。"
            else -> "Good day. All vocal synthesis parameters are calibrated and ready at your service."
        }
        val result = ttsManager.speak(
            text = phrase,
            language = targetLang,
            rate = current.speechRate,
            pitch = current.speechPitch
        )
        handleSpeakFeedback(result, targetLang, current.language)
    }

    fun toggleSpeakMessage(message: MessageEntity) {
        val currentTts = ttsState.value
        val currentSettings = settings.value

        if (currentTts.isSpeaking && currentTts.speakingMessageId == message.id) {
            ttsManager.stop()
        } else {
            val resolvedLang = MultilingualManager.resolveTtsLanguage(
                text = message.content,
                messageLangCode = message.languageCode,
                voicePreference = currentSettings.voiceLanguage,
                uiLanguage = currentSettings.language
            )
            val result = ttsManager.speak(
                text = message.content,
                language = resolvedLang,
                rate = currentSettings.speechRate,
                pitch = currentSettings.speechPitch,
                messageId = message.id
            )
            handleSpeakFeedback(result, resolvedLang, currentSettings.language)
        }
    }

    private fun handleSpeakFeedback(
        result: TtsSpeakResult,
        targetLang: ConversationLanguage,
        uiLanguage: AppLanguage
    ) {
        val strings = stringsFor(uiLanguage)
        when (result) {
            TtsSpeakResult.STARTED -> {
                if (TtsSystemActions.isMediaVolumeMuted(getApplication())) {
                    emitToast(strings.ttsMutedMsg)
                }
            }
            TtsSpeakResult.NOT_READY -> emitToast(strings.ttsNotReadyMsg)
            TtsSpeakResult.UNAVAILABLE -> emitToast(strings.ttsUnavailableMsg)
            TtsSpeakResult.MISSING_LANGUAGE -> {
                val msg = if (uiLanguage == AppLanguage.RUSSIAN) {
                    "Голосовой пакет для ${targetLang.nativeName} не установлен на устройстве. Установите его в настройках TTS."
                } else {
                    "No device TTS voice pack installed for ${targetLang.displayName}. Install it in TTS settings."
                }
                emitToast(msg)
            }
            TtsSpeakResult.ERROR -> emitToast(strings.ttsErrorMsg)
        }
    }

    fun stopSpeaking() {
        ttsManager.stop()
    }

    fun startVoiceInput() {
        val currentSettings = settings.value
        val strings = stringsFor(currentSettings.language)

        if (!speechManager.isAvailable()) {
            emitToast(strings.micUnavailableMsg)
            return
        }

        // Interrupt TTS immediately so JARVIS never listens to itself
        ttsManager.stop()

        val recognitionBcp47 = MultilingualManager.resolveRecognitionBcp47(
            voicePreference = currentSettings.voiceLanguage,
            uiLanguage = currentSettings.language
        )

        speechManager.startListening(
            bcp47 = recognitionBcp47,
            onFinalResult = { spokenText ->
                sendPrompt(spokenText, isVoiceInput = true)
            },
            onNoMatch = {
                emitToast(strings.micNoMatchMsg)
            },
            onError = { errorCode ->
                val hint = mapSpeechError(errorCode, currentSettings.language)
                emitToast(hint)
            }
        )
    }

    fun stopVoiceInput() {
        speechManager.stopListening()
    }

    fun dismissError() {
        _aiError.value = null
    }

    fun cancelGeneration() {
        activeGenerationJob?.cancel()
        activeGenerationJob = null
        _streamingText.value = null
        _isProcessing.value = false
    }

    fun retryLastPrompt() {
        val prompt = lastFailedPrompt ?: return
        val wasVoice = lastFailedWasVoice
        _aiError.value = null
        sendPrompt(prompt, isVoiceInput = wasVoice, isRetry = true)
    }

    fun sendPrompt(text: String, isVoiceInput: Boolean = false, isRetry: Boolean = false) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || _isProcessing.value) return

        val currentSettings = settings.value
        val strings = stringsFor(currentSettings.language)
        ttsManager.stop()
        _aiError.value = null

        val userDetectedLang = MultilingualManager.detectLanguage(
            text = trimmed,
            fallback = resolvePreferredTtsLanguage(currentSettings)
        )

        activeGenerationJob?.cancel()
        activeGenerationJob = viewModelScope.launch {
            _isProcessing.value = true
            _streamingText.value = null
            try {
                val convId = _activeConversationId.value ?: repository.createConversation(
                    title = trimmed.take(42).ifBlank { strings.defaultConversationTitle },
                    language = currentSettings.language
                ).also { _activeConversationId.value = it }

                val priorTurns = activeMessages.value
                    .let { list ->
                        // On retry, exclude the dangling user prompt we already saved right before failing
                        if (isRetry && list.lastOrNull()?.isUser == true && list.lastOrNull()?.content == trimmed) {
                            list.dropLast(1)
                        } else {
                            list
                        }
                    }
                    .takeLast(18)
                    .map { AiConversationTurn(isUser = it.isUser, content = it.content) }

                val convTitle = conversations.value.firstOrNull { it.id == convId }?.title
                    ?.ifBlank { null }
                    ?: trimmed.take(42).ifBlank { strings.defaultConversationTitle }

                if (!isRetry) {
                    repository.addMessage(
                        conversationId = convId,
                        isUser = true,
                        content = trimmed,
                        languageCode = userDetectedLang.code,
                        isVoiceInput = isVoiceInput,
                        engineId = currentSettings.backendMode.id
                    )
                    if (currentSettings.cloudSyncEnabled && Firebase.auth.currentUser != null) {
                        val userMsgCount = priorTurns.size + 1
                        viewModelScope.launch {
                            _cloudSyncStatus.value = CloudSyncStatus.Syncing
                            val syncResult = cloudRepository.syncConversationMessage(
                                conversationId = convId.toString(),
                                title = convTitle,
                                messagePreview = trimmed,
                                messageCount = userMsgCount,
                                isUser = true,
                                content = trimmed,
                                languageCode = userDetectedLang.code,
                                voiceInput = isVoiceInput,
                                engineId = currentSettings.backendMode.id
                            )
                            syncResult.onSuccess {
                                _cloudSyncStatus.value = CloudSyncStatus.Synced(System.currentTimeMillis())
                            }.onFailure { err ->
                                val isRu = currentSettings.language == AppLanguage.RUSSIAN
                                _cloudSyncStatus.value = CloudSyncStatus.Error(
                                    formatFriendlyFirestoreError(err, isRu)
                                )
                            }
                        }
                    }
                }

                val longTermMemories = if (currentSettings.useLongTermMemory) {
                    val memState = memoryState.value
                    if (memState is MemoryUiState.Success) {
                        memState.items.take(30).map { "[${it.category}] ${it.content}" }
                    } else {
                        emptyList()
                    }
                } else {
                    emptyList()
                }

                val engine = engineProvider.getEngine(currentSettings.backendMode)
                var completedResponseText: String? = null
                var completedEngineId = engine.engineId
                var completedLang = userDetectedLang

                engine.streamReply(
                    AiRequest(
                        prompt = trimmed,
                        language = currentSettings.language,
                        preferredConversationLanguage = currentSettings.voiceLanguage,
                        history = priorTurns,
                        isVoiceInput = isVoiceInput,
                        longTermMemories = longTermMemories
                    )
                ).collect { event ->
                    when (event) {
                        is AiStreamEvent.PartialText -> {
                            _streamingText.value = event.fullText
                        }
                        is AiStreamEvent.Completed -> {
                            completedResponseText = event.response.text
                            completedEngineId = event.response.engineId
                            completedLang = event.response.detectedLanguage
                            _streamingText.value = null
                        }
                    }
                }

                val finalReply = completedResponseText?.trim().orEmpty()
                if (finalReply.isEmpty()) {
                    throw IllegalStateException("AI engine returned an empty response.")
                }

                lastFailedPrompt = null
                val assistantMsgId = repository.addMessage(
                    conversationId = convId,
                    isUser = false,
                    content = finalReply,
                    languageCode = completedLang.code,
                    isVoiceInput = false,
                    engineId = completedEngineId
                )

                if (currentSettings.cloudSyncEnabled && Firebase.auth.currentUser != null) {
                    val assistantMsgCount = priorTurns.size + 2
                    viewModelScope.launch {
                        _cloudSyncStatus.value = CloudSyncStatus.Syncing
                        val syncResult = cloudRepository.syncConversationMessage(
                            conversationId = convId.toString(),
                            title = convTitle,
                            messagePreview = finalReply,
                            messageCount = assistantMsgCount,
                            isUser = false,
                            content = finalReply,
                            languageCode = completedLang.code,
                            voiceInput = false,
                            engineId = completedEngineId
                        )
                        syncResult.onSuccess {
                            _cloudSyncStatus.value = CloudSyncStatus.Synced(System.currentTimeMillis())
                        }.onFailure { err ->
                            val isRu = currentSettings.language == AppLanguage.RUSSIAN
                            _cloudSyncStatus.value = CloudSyncStatus.Error(
                                formatFriendlyFirestoreError(err, isRu)
                            )
                        }
                    }
                }

                val shouldSpeak = currentSettings.autoSpeakResponses && _destination.value == JarvisDestination.CORE
                if (shouldSpeak) {
                    val ttsLang = MultilingualManager.resolveTtsLanguage(
                        text = finalReply,
                        messageLangCode = completedLang.code,
                        voicePreference = currentSettings.voiceLanguage,
                        uiLanguage = currentSettings.language
                    )
                    val autoListenAfter = currentSettings.continuousVoiceMode && isVoiceInput
                    val result = ttsManager.speak(
                        text = finalReply,
                        language = ttsLang,
                        rate = currentSettings.speechRate,
                        pitch = currentSettings.speechPitch,
                        messageId = assistantMsgId,
                        onDone = if (autoListenAfter) {
                            {
                                viewModelScope.launch {
                                    delay(320L)
                                    if (settings.value.continuousVoiceMode &&
                                        _destination.value == JarvisDestination.CORE &&
                                        !_isProcessing.value &&
                                        !speechState.value.isListening
                                    ) {
                                        startVoiceInput()
                                    }
                                }
                            }
                        } else null
                    )
                    handleSpeakFeedback(result, ttsLang, currentSettings.language)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI generation timed out", e)
                lastFailedPrompt = trimmed
                lastFailedWasVoice = isVoiceInput
                _aiError.value = if (currentSettings.language == AppLanguage.RUSSIAN) {
                    "Превышено время ожидания ответа Gemini. Проверьте сеть и попробуйте снова."
                } else {
                    "Gemini request timed out. Please check your connection and try again."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI generation failed", e)
                lastFailedPrompt = trimmed
                lastFailedWasVoice = isVoiceInput
                _aiError.value = formatFriendlyAiError(e, currentSettings.language)
            } finally {
                _streamingText.value = null
                _isProcessing.value = false
                activeGenerationJob = null
            }
        }
    }

    private fun formatFriendlyAiError(e: Exception, uiLanguage: AppLanguage): String {
        val raw = e.localizedMessage?.takeIf { it.isNotBlank() } ?: e.message.orEmpty()
        val lower = raw.lowercase()
        val isRu = uiLanguage == AppLanguage.RUSSIAN
        return when {
            "app check" in lower || "403" in lower -> if (isRu) {
                "Ошибка проверки безопасности App Check (HTTP 403). Убедитесь, что приложение запущено через среду AI Studio с настроенным Firebase AI Logic."
            } else {
                "App Check attestation failed (HTTP 403). Ensure Firebase AI Logic is provisioned for this build."
            }
            "unable to resolve host" in lower || "network" in lower || "failed to connect" in lower -> if (isRu) {
                "Нет подключения к сети. Проверьте интернет или переключитесь на локальный офлайн-режим в настройках."
            } else {
                "No network connection. Check your internet or switch to Local Offline Engine in Settings."
            }
            "429" in lower || "quota" in lower || "resource_exhausted" in lower -> if (isRu) {
                "Превышен лимит запросов к Gemini. Повторите через несколько секунд."
            } else {
                "Gemini rate limit reached. Please retry in a few seconds."
            }
            raw.isNotBlank() -> raw
            else -> if (isRu) "Не удалось получить ответ от Gemini." else "Failed to receive a response from Gemini."
        }
    }

    fun emitToast(message: String) {
        _toastEvents.tryEmit(message)
    }

    private fun mapSpeechError(errorCode: Int, language: AppLanguage): String {
        val isRu = language == AppLanguage.RUSSIAN
        return when (errorCode) {
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                if (isRu) "Нет разрешения на использование микрофона."
                else "Microphone permission is required for voice input."

            SpeechRecognizer.ERROR_AUDIO ->
                if (isRu) "Ошибка аудиопотока. Проверьте микрофон."
                else "Audio recording issue. Please check your microphone."

            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                if (isRu) "Распознавание речи требует сети или офлайн-пакета языка."
                else "Speech recognition needs network access or an offline language pack."

            SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                if (isRu) "Распознаватель занят. Попробуйте через секунду."
                else "Speech service is busy. Please try again in a moment."

            SpeechRecognizer.ERROR_SERVER ->
                if (isRu) "Сервис распознавания речи временно недоступен."
                else "Speech recognition server is temporarily unavailable."

            else ->
                if (isRu) "Служба распознавания речи недоступна. Используйте ввод текста."
                else "Speech recognition is unavailable here. You can type commands below."
        }
    }

    override fun onCleared() {
        activeGenerationJob?.cancel()
        speechManager.destroy()
        ttsManager.shutdown()
        super.onCleared()
    }
}

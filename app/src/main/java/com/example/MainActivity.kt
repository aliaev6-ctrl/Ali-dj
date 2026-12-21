package com.example

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.ai.configureAppCheck
import com.example.core.auth.onGoogleSignInClicked
import com.example.core.auth.signOutGoogle
import com.example.core.localization.AppLanguage
import com.example.core.localization.stringsFor
import com.example.ui.JarvisDestination
import com.example.ui.JarvisViewModel
import com.example.ui.components.JarvisBottomNavBar
import com.example.ui.components.JarvisNavigationRail
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CoreConsoleScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StartupScreen
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.HudSurfaceElevated
import com.example.ui.theme.IceWhite
import com.example.ui.theme.JarvisTheme
import com.example.ui.theme.VoidBlack
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // STEP 1: Configure App Check with launch intent before any UI, ViewModel, or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            JarvisTheme {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                val credentialManager = remember(context) { CredentialManager.create(context) }
                var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

                DisposableEffect(Unit) {
                    val listener = FirebaseAuth.AuthStateListener { auth ->
                        currentUser = auth.currentUser
                    }
                    Firebase.auth.addAuthStateListener(listener)
                    onDispose { Firebase.auth.removeAuthStateListener(listener) }
                }

                val activeUser = currentUser
                if (activeUser == null) {
                    AuthScreen(
                        onAuthSuccess = {
                            currentUser = Firebase.auth.currentUser
                        }
                    )
                } else {
                    key(activeUser.uid) {
                        val app = context.applicationContext as Application
                        val vm: JarvisViewModel = viewModel(
                            key = activeUser.uid,
                            factory = viewModelFactory {
                                initializer { JarvisViewModel(app) }
                            }
                        )
                        JarvisAppRoot(
                            viewModel = vm,
                            isSignedIn = true,
                            userDisplayName = activeUser.displayName,
                            userEmail = activeUser.email,
                            onSignIn = {
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                                    onAuthError = { msg -> vm.emitToast(msg) },
                                    scope = scope
                                )
                            },
                            onSignOut = {
                                signOutGoogle(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onBeforeSignOut = vm::prepareForSignOut
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun JarvisAppRoot(
    viewModel: JarvisViewModel,
    isSignedIn: Boolean,
    userDisplayName: String?,
    userEmail: String?,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit
) {
    val showStartup by viewModel.showStartup.collectAsStateWithLifecycle()
    val destination by viewModel.destination.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val speechState by viewModel.speechState.collectAsStateWithLifecycle()
    val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()
    val isProcessing by viewModel.isProcessing.collectAsStateWithLifecycle()
    val streamingText by viewModel.streamingText.collectAsStateWithLifecycle()
    val aiError by viewModel.aiError.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val activeConversationId by viewModel.activeConversationId.collectAsStateWithLifecycle()
    val messages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val memoryState by viewModel.memoryState.collectAsStateWithLifecycle()
    val isSavingMemory by viewModel.isSavingMemory.collectAsStateWithLifecycle()
    val cloudSyncStatus by viewModel.cloudSyncStatus.collectAsStateWithLifecycle()
    val cloudConversationCount by viewModel.cloudConversationCount.collectAsStateWithLifecycle()

    val strings = remember(settings.language) { stringsFor(settings.language) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    Crossfade(
        targetState = showStartup,
        animationSpec = tween(durationMillis = 480),
        label = "startup_crossfade"
    ) { isBooting ->
        if (isBooting) {
            StartupScreen(
                strings = strings,
                enhancedGlow = settings.enhancedCoreGlow,
                onBootComplete = viewModel::dismissStartup
            )
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(VoidBlack)
            ) {
                val useNavRail = maxWidth >= 680.dp

                Scaffold(
                    containerColor = VoidBlack,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = {
                        SnackbarHost(hostState = snackbarHostState) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = HudSurfaceElevated,
                                contentColor = IceWhite,
                                actionColor = ArcCyan,
                                modifier = Modifier.padding(bottom = if (useNavRail) 12.dp else 4.dp)
                            )
                        }
                    },
                    bottomBar = {
                        if (!useNavRail) {
                            JarvisBottomNavBar(
                                current = destination,
                                strings = strings,
                                onSelect = viewModel::navigateTo
                            )
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .windowInsetsPadding(WindowInsets.statusBars)
                    ) {
                        if (useNavRail) {
                            JarvisNavigationRail(
                                current = destination,
                                strings = strings,
                                onSelect = viewModel::navigateTo,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                AnimatedContent(
                                    targetState = destination,
                                    transitionSpec = {
                                        fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                                    },
                                    label = "destination_transition"
                                ) { target ->
                                    when (target) {
                                        JarvisDestination.CORE -> CoreConsoleScreen(
                                            strings = strings,
                                            settings = settings,
                                            messages = messages,
                                            speechState = speechState,
                                            ttsState = ttsState,
                                            isProcessing = isProcessing,
                                            streamingText = streamingText,
                                            aiError = aiError,
                                            onSendPrompt = { viewModel.sendPrompt(it, isVoiceInput = false) },
                                            onCancelGeneration = viewModel::cancelGeneration,
                                            onRetryLastPrompt = viewModel::retryLastPrompt,
                                            onDismissError = viewModel::dismissError,
                                            onStartVoice = viewModel::startVoiceInput,
                                            onStopVoice = viewModel::stopVoiceInput,
                                            onToggleContinuousVoice = {
                                                viewModel.setContinuousVoiceMode(!settings.continuousVoiceMode)
                                            },
                                            onToggleSpeakMessage = viewModel::toggleSpeakMessage,
                                            onStopSpeaking = viewModel::stopSpeaking,
                                            onToggleLanguage = viewModel::toggleLanguage,
                                            onNewSession = viewModel::startNewSession,
                                            onRefreshTts = viewModel::refreshTts,
                                            onToast = viewModel::emitToast
                                        )

                                        JarvisDestination.HISTORY -> HistoryScreen(
                                            strings = strings,
                                            conversations = conversations,
                                            activeConversationId = activeConversationId,
                                            onOpenConversation = viewModel::openConversation,
                                            onDeleteConversation = viewModel::deleteConversation,
                                            onClearAll = viewModel::clearAllHistory,
                                            onGoToCore = { viewModel.navigateTo(JarvisDestination.CORE) },
                                            cloudSyncStatus = cloudSyncStatus,
                                            isRu = settings.language == AppLanguage.RUSSIAN
                                        )

                                        JarvisDestination.MEMORY -> MemoryScreen(
                                            language = settings.language,
                                            useLongTermMemory = settings.useLongTermMemory,
                                            memoryState = memoryState,
                                            isSavingMemory = isSavingMemory,
                                            onAddMemory = viewModel::addMemory,
                                            onUpdateMemory = viewModel::updateMemory,
                                            onDeleteMemory = viewModel::deleteMemory,
                                            onRetry = viewModel::retryMemorySync,
                                            onGoToCore = { viewModel.navigateTo(JarvisDestination.CORE) }
                                        )

                                        JarvisDestination.SETTINGS -> SettingsScreen(
                                            strings = strings,
                                            settings = settings,
                                            ttsState = ttsState,
                                            savedSessionsCount = conversations.size,
                                            cloudSessionsCount = cloudConversationCount,
                                            cloudSyncStatus = cloudSyncStatus,
                                            isSignedIn = isSignedIn,
                                            userDisplayName = userDisplayName,
                                            userEmail = userEmail,
                                            memoryState = memoryState,
                                            onSetLanguage = viewModel::setLanguage,
                                            onSetVoiceLanguage = viewModel::setVoiceLanguage,
                                            onSetAutoSpeak = viewModel::setAutoSpeak,
                                            onSetContinuousVoice = viewModel::setContinuousVoiceMode,
                                            onSetSpeechRate = viewModel::setSpeechRate,
                                            onSetSpeechPitch = viewModel::setSpeechPitch,
                                            onTestVoice = viewModel::testVoiceOutput,
                                            onRefreshTts = viewModel::refreshTts,
                                            onSetHaptic = viewModel::setHapticFeedback,
                                            onSetEnhancedGlow = viewModel::setEnhancedCoreGlow,
                                            onSetBackendMode = viewModel::setBackendMode,
                                            onSetCloudSync = viewModel::setCloudSyncEnabled,
                                            onSetUseLongTermMemory = viewModel::setUseLongTermMemory,
                                            onSyncNow = viewModel::syncLocalConversationsNow,
                                            onRetryCloudSync = viewModel::retryCloudSync,
                                            onRetryMemorySync = viewModel::retryMemorySync,
                                            onOpenMemoryManager = { viewModel.navigateTo(JarvisDestination.MEMORY) },
                                            onSignIn = onSignIn,
                                            onSignOut = onSignOut,
                                            onReplayStartup = viewModel::replayStartup,
                                            onGoToCore = { viewModel.navigateTo(JarvisDestination.CORE) },
                                            onToast = viewModel::emitToast
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

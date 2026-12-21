package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.core.localization.AppLanguage
import com.example.core.localization.JarvisStrings
import com.example.core.localization.MultilingualManager
import com.example.core.voice.SpeechRecognitionState
import com.example.core.voice.TtsState
import com.example.core.voice.TtsSystemActions
import com.example.data.local.MessageEntity
import com.example.data.settings.AiBackendMode
import com.example.data.settings.JarvisSettings
import com.example.ui.CoreVisualState
import com.example.ui.components.ArcReactorCore
import com.example.ui.components.HudStatusBadge
import com.example.ui.components.ListeningWaveformBar
import com.example.ui.theme.ArcAzure
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.ArcCyanGlow
import com.example.ui.theme.ArcIndigo
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.FrostBlue
import com.example.ui.theme.HudBorder
import com.example.ui.theme.HudSurface
import com.example.ui.theme.HudSurfaceElevated
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ReactorRed
import com.example.ui.theme.StarkAmber
import com.example.ui.theme.SteelMuted
import com.example.ui.theme.VoidBlack
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoreConsoleScreen(
    strings: JarvisStrings,
    settings: JarvisSettings,
    messages: List<MessageEntity>,
    speechState: SpeechRecognitionState,
    ttsState: TtsState,
    isProcessing: Boolean,
    streamingText: String?,
    aiError: String?,
    onSendPrompt: (String) -> Unit,
    onCancelGeneration: () -> Unit,
    onRetryLastPrompt: () -> Unit,
    onDismissError: () -> Unit,
    onStartVoice: () -> Unit,
    onStopVoice: () -> Unit,
    onToggleContinuousVoice: () -> Unit,
    onToggleSpeakMessage: (MessageEntity) -> Unit,
    onStopSpeaking: () -> Unit,
    onToggleLanguage: () -> Unit,
    onNewSession: () -> Unit,
    onRefreshTts: () -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current

    var draftText by rememberSaveable { mutableStateOf("") }
    var showPermissionDialog by remember { mutableStateOf(false) }
    var isMediaMuted by remember { mutableStateOf(TtsSystemActions.isMediaVolumeMuted(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isMediaMuted = TtsSystemActions.isMediaVolumeMuted(context)
                onRefreshTts()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val coreState = when {
        speechState.isListening -> CoreVisualState.LISTENING
        isProcessing -> CoreVisualState.PROCESSING
        ttsState.isSpeaking -> CoreVisualState.SPEAKING
        else -> CoreVisualState.IDLE
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onStartVoice()
        } else {
            showPermissionDialog = true
        }
    }

    fun handleMicTap() {
        if (settings.hapticFeedback) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        if (speechState.isListening) {
            onStopVoice()
            return
        }
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            onStartVoice()
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun submitDraft() {
        val text = draftText.trim()
        if (text.isEmpty() || isProcessing) return
        if (settings.hapticFeedback) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        onSendPrompt(text)
        draftText = ""
    }

    val listState = rememberLazyListState()
    LaunchedEffect(messages.size, isProcessing, streamingText?.length) {
        val totalItems = messages.size + if (!streamingText.isNullOrEmpty()) 1 else 0
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(VoidBlack, DeepObsidian, Color(0xFF061529), VoidBlack)
                )
            )
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top HUD Console Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 800.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = strings.appTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = IceWhite
                )
                HudStatusBadge(coreState = coreState, strings = strings)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Language quick toggle (min 48.dp touch target)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = ArcCyan),
                            onClick = onToggleLanguage
                        )
                        .padding(horizontal = 4.dp)
                        .testTag("language_toggle_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(HudSurface)
                            .border(1.dp, HudBorder, RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = settings.language.shortCode,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = ArcCyan
                        )
                        Text(
                            text = if (settings.language == AppLanguage.ENGLISH) " / RU" else " / EN",
                            style = MaterialTheme.typography.labelSmall,
                            color = SteelMuted
                        )
                    }
                }

                IconButton(
                    onClick = onNewSession,
                    modifier = Modifier.testTag("new_session_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddComment,
                        contentDescription = stringResource(R.string.cd_new_conversation),
                        tint = FrostBlue,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Actionable TTS Warning Banner when audio/voice pack is unavailable or muted
        val ttsAlertText = when {
            ttsState.isUnavailable -> strings.ttsUnavailableMsg
            ttsState.missingLanguage != null -> strings.ttsMissingLangMsg
            settings.autoSpeakResponses && isMediaMuted -> strings.ttsMutedBanner
            else -> null
        }
        AnimatedVisibility(
            visible = ttsAlertText != null,
            enter = fadeIn() + slideInVertically(),
            exit = fadeOut()
        ) {
            if (ttsAlertText != null) {
                val isCritical = ttsState.isUnavailable
                val accent = if (isCritical) ReactorRed else StarkAmber
                val showSettingsAction = ttsState.isUnavailable || ttsState.missingLanguage != null
                Surface(
                    color = accent.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("tts_alert_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = ttsAlertText,
                            style = MaterialTheme.typography.bodySmall,
                            color = IceWhite,
                            modifier = Modifier.weight(1f)
                        )
                        if (showSettingsAction) {
                            TextButton(
                                onClick = {
                                    val opened = if (ttsState.missingLanguage != null) {
                                        TtsSystemActions.installTtsVoiceData(context)
                                    } else {
                                        TtsSystemActions.openTtsSettings(context)
                                    }
                                    if (!opened) {
                                        onToast(strings.ttsSettingsUnavailableMsg)
                                    }
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("tts_banner_action_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Settings,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (ttsState.missingLanguage != null) {
                                        strings.ttsInstallVoiceButton
                                    } else {
                                        strings.ttsOpenSettingsButton
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                            }
                        }
                    }
                }
            }
        }

        // Transparent AI Error Recovery Banner
        AnimatedVisibility(
            visible = aiError != null,
            enter = fadeIn() + slideInVertically(),
            exit = fadeOut()
        ) {
            if (aiError != null) {
                Surface(
                    color = ReactorRed.copy(alpha = 0.13f),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ReactorRed.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("ai_error_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = ReactorRed,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.aiErrorTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = ReactorRed
                                )
                                Text(
                                    text = aiError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = IceWhite
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TextButton(
                                onClick = onDismissError,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(strings.aiDismissButton, color = SteelMuted)
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Button(
                                onClick = onRetryLastPrompt,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ArcCyan,
                                    contentColor = VoidBlack
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("ai_retry_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.aiRetryButton, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Main Adaptive Body: Hero Core when empty, Compact Core + Chat Stream when active
        if (messages.isEmpty() && streamingText.isNullOrEmpty()) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                ArcReactorCore(
                    coreState = coreState,
                    rmsLevel = speechState.rmsNormalized,
                    enhancedGlow = settings.enhancedCoreGlow,
                    contentDescriptionText = stringResource(R.string.cd_jarvis_core),
                    size = 212.dp,
                    onClick = ::handleMicTap
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Animated Listening / Speaking Indicator
                AnimatedVisibility(
                    visible = coreState != CoreVisualState.IDLE,
                    enter = fadeIn() + slideInVertically(),
                    exit = fadeOut()
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        ListeningWaveformBar(
                            coreState = coreState,
                            rmsLevel = speechState.rmsNormalized
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }

                Text(
                    text = when (coreState) {
                        CoreVisualState.LISTENING -> strings.coreListeningTitle
                        CoreVisualState.PROCESSING -> strings.coreProcessingTitle
                        CoreVisualState.SPEAKING -> strings.coreSpeakingTitle
                        CoreVisualState.IDLE -> strings.coreIdleTitle
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = when (coreState) {
                        CoreVisualState.LISTENING -> ArcCyanGlow
                        CoreVisualState.PROCESSING -> StarkAmber
                        CoreVisualState.SPEAKING -> ArcAzure
                        CoreVisualState.IDLE -> IceWhite
                    },
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Live partial speech transcript pill OR subtitle
                if (speechState.isListening && speechState.partialText.isNotBlank()) {
                    Surface(
                        color = HudSurfaceElevated.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, ArcCyan.copy(alpha = 0.6f)),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = "“${speechState.partialText}”",
                            style = MaterialTheme.typography.bodyLarge,
                            color = ArcCyanGlow,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                } else {
                    Text(
                        text = if (speechState.isListening) strings.coreListeningHint else strings.coreIdleSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SteelMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Active Engine Telemetry Tag + Hands-Free Voice Toggle
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val activeEngineLabel = if (settings.backendMode == AiBackendMode.GEMINI_AI) {
                        strings.statusGeminiMode
                    } else {
                        strings.statusDemoMode
                    }
                    Text(
                        text = activeEngineLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = ArcCyan.copy(alpha = 0.9f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ArcIndigo.copy(alpha = 0.55f))
                            .border(1.dp, ArcCyan.copy(alpha = 0.4f), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                    Surface(
                        onClick = onToggleContinuousVoice,
                        color = if (settings.continuousVoiceMode) ArcCyan.copy(alpha = 0.16f) else HudSurface.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(50),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (settings.continuousVoiceMode) ArcCyan else HudBorder
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("continuous_voice_chip")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Hearing,
                                contentDescription = strings.continuousVoiceTitle,
                                tint = if (settings.continuousVoiceMode) ArcCyanGlow else SteelMuted,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = strings.continuousVoiceShort,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (settings.continuousVoiceMode) ArcCyanGlow else SteelMuted
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Bilingual Quick Command Chips
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    strings.quickPrompts.forEach { prompt ->
                        Surface(
                            onClick = { onSendPrompt(prompt) },
                            color = HudSurface.copy(alpha = 0.88f),
                            shape = RoundedCornerShape(50),
                            border = androidx.compose.foundation.BorderStroke(1.dp, HudBorder),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("quick_prompt_chip")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = prompt,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = FrostBlue
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Active conversation header with compact glowing core
            Surface(
                color = HudSurface.copy(alpha = 0.72f),
                shape = RoundedCornerShape(18.dp),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (coreState == CoreVisualState.LISTENING) ArcCyan.copy(alpha = 0.7f) else HudBorder.copy(alpha = 0.6f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        ArcReactorCore(
                            coreState = coreState,
                            rmsLevel = speechState.rmsNormalized,
                            enhancedGlow = settings.enhancedCoreGlow,
                            contentDescriptionText = stringResource(R.string.cd_jarvis_core),
                            size = 56.dp,
                            onClick = ::handleMicTap
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (coreState) {
                                    CoreVisualState.LISTENING -> strings.coreListeningTitle
                                    CoreVisualState.PROCESSING -> if (!streamingText.isNullOrEmpty()) strings.statusStreaming else strings.coreProcessingTitle
                                    CoreVisualState.SPEAKING -> strings.coreSpeakingTitle
                                    CoreVisualState.IDLE -> if (settings.backendMode == AiBackendMode.GEMINI_AI) strings.statusGeminiMode else strings.statusDemoMode
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = when (coreState) {
                                    CoreVisualState.LISTENING -> ArcCyanGlow
                                    CoreVisualState.PROCESSING -> StarkAmber
                                    CoreVisualState.SPEAKING -> ArcAzure
                                    CoreVisualState.IDLE -> ArcCyan
                                }
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            if (speechState.isListening && speechState.partialText.isNotBlank()) {
                                Text(
                                    text = "“${speechState.partialText}”",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = IceWhite,
                                    maxLines = 2
                                )
                            } else if (coreState != CoreVisualState.IDLE) {
                                ListeningWaveformBar(
                                    coreState = coreState,
                                    rmsLevel = speechState.rmsNormalized,
                                    barCount = 16,
                                    modifier = Modifier.height(20.dp)
                                )
                            } else {
                                Text(
                                    text = if (settings.continuousVoiceMode) {
                                        "${strings.brandTagline} · ${strings.continuousVoiceShort}"
                                    } else {
                                        strings.brandTagline
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SteelMuted
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isProcessing) {
                            IconButton(
                                onClick = onCancelGeneration,
                                modifier = Modifier.testTag("stop_generation_header_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Stop,
                                    contentDescription = strings.stopGenerationLabel,
                                    tint = StarkAmber
                                )
                            }
                        } else if (ttsState.isSpeaking) {
                            IconButton(
                                onClick = onStopSpeaking,
                                modifier = Modifier.testTag("stop_tts_header_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Stop,
                                    contentDescription = stringResource(R.string.cd_stop_voice),
                                    tint = ArcCyanGlow
                                )
                            }
                        }
                    }
                }
            }

            // Chat Message List
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    ChatMessageBubble(
                        message = msg,
                        strings = strings,
                        isCurrentlySpeaking = ttsState.isSpeaking && ttsState.speakingMessageId == msg.id,
                        onToggleSpeak = { onToggleSpeakMessage(msg) },
                        onCopy = {
                            clipboardManager.setText(AnnotatedString(msg.content))
                            onToast(strings.copiedToast)
                        }
                    )
                }

                if (!streamingText.isNullOrEmpty()) {
                    item(key = "streaming_bubble") {
                        StreamingAssistantBubble(
                            text = streamingText,
                            strings = strings
                        )
                    }
                }
            }
        }

        // Bottom Command Dock with Large Glowing Microphone Button
        Surface(
            color = DeepObsidian.copy(alpha = 0.96f),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, HudBorder.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 800.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    placeholder = {
                        Text(
                            text = strings.inputPlaceholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SteelMuted
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ArcCyan,
                        unfocusedBorderColor = HudBorder,
                        focusedContainerColor = HudSurface,
                        unfocusedContainerColor = HudSurface.copy(alpha = 0.85f),
                        cursorColor = ArcCyan,
                        focusedTextColor = IceWhite,
                        unfocusedTextColor = IceWhite
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { submitDraft() }),
                    trailingIcon = {
                        if (draftText.isNotBlank()) {
                            IconButton(
                                onClick = ::submitDraft,
                                enabled = !isProcessing,
                                modifier = Modifier.testTag("send_message_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = stringResource(R.string.cd_send_message),
                                    tint = ArcCyan
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("command_input_field")
                )

                // Signature Large Glowing Microphone Button (64.dp)
                GlowingMicrophoneButton(
                    isListening = speechState.isListening,
                    rmsLevel = speechState.rmsNormalized,
                    onClick = ::handleMicTap
                )
            }
        }
    }

    if (showPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showPermissionDialog = false },
            containerColor = HudSurfaceElevated,
            titleContentColor = IceWhite,
            textContentColor = FrostBlue,
            icon = {
                Icon(
                    imageVector = Icons.Filled.MicOff,
                    contentDescription = null,
                    tint = StarkAmber
                )
            },
            title = {
                Text(
                    text = strings.micPermissionTitle,
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = strings.micPermissionBody,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPermissionDialog = false
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                        context.startActivity(intent)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ArcCyan,
                        contentColor = VoidBlack
                    )
                ) {
                    Text(strings.micPermissionSettings)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPermissionDialog = false }) {
                    Text(strings.micPermissionDeny, color = SteelMuted)
                }
            }
        )
    }
}

@Composable
private fun GlowingMicrophoneButton(
    isListening: Boolean,
    rmsLevel: Float,
    onClick: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "mic_pulse")
    val pulse by infinite.animateFloat(
        initialValue = 1f,
        targetValue = if (isListening) 1.18f else 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isListening) 550 else 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mic_scale"
    )
    val glowAlpha by animateColorAsState(
        targetValue = if (isListening) ReactorRed else ArcCyan,
        animationSpec = tween(250),
        label = "mic_tint"
    )

    val dynamicScale = if (isListening) (pulse + rmsLevel * 0.14f).coerceAtMost(1.28f) else pulse

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(64.dp)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glowAlpha.copy(alpha = if (isListening) 0.55f else 0.32f),
                            Color.Transparent
                        )
                    ),
                    radius = (size.minDimension / 2f) * dynamicScale * 1.12f
                )
            }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(60.dp)
                .scale(if (isListening) 1.04f else 1f)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = if (isListening) {
                            listOf(ReactorRed, Color(0xFFFF1744))
                        } else {
                            listOf(ArcCyanGlow, ArcAzure)
                        }
                    )
                )
                .border(
                    width = 2.dp,
                    color = Color.White.copy(alpha = if (isListening) 0.7f else 0.45f),
                    shape = CircleShape
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = true, color = Color.White),
                    onClick = onClick
                )
                .testTag("microphone_button")
        ) {
            Icon(
                imageVector = if (isListening) Icons.Filled.GraphicEq else Icons.Filled.Mic,
                contentDescription = stringResource(R.string.cd_microphone_button),
                tint = VoidBlack,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: MessageEntity,
    strings: JarvisStrings,
    isCurrentlySpeaking: Boolean,
    onToggleSpeak: () -> Unit,
    onCopy: () -> Unit
) {
    val timeText = remember(message.timestamp) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.timestamp))
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        if (message.isUser) {
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.widthIn(max = 310.dp)
            ) {
                Surface(
                    color = ArcIndigo.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = 18.dp,
                        bottomEnd = 4.dp
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ArcAzure.copy(alpha = 0.55f))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = strings.userRoleLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = ArcCyan
                            )
                            if (message.isVoiceInput) {
                                Icon(
                                    imageVector = Icons.Filled.Mic,
                                    contentDescription = strings.voiceTag,
                                    tint = ArcCyanGlow,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Text(
                                text = timeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = SteelMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = message.content,
                            style = MaterialTheme.typography.bodyLarge,
                            color = IceWhite
                        )
                    }
                }
            }
        } else {
            Column(
                horizontalAlignment = Alignment.Start,
                modifier = Modifier.widthIn(max = 330.dp)
            ) {
                Surface(
                    color = HudSurface.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(
                        topStart = 4.dp,
                        topEnd = 18.dp,
                        bottomStart = 18.dp,
                        bottomEnd = 18.dp
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (isCurrentlySpeaking) ArcCyan else HudBorder
                    )
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        // Left cyan accent rail
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(42.dp)
                                .padding(top = 10.dp)
                                .background(
                                    if (isCurrentlySpeaking) ArcCyanGlow else ArcCyan,
                                    RoundedCornerShape(2.dp)
                                )
                        )
                        Column(
                            modifier = Modifier
                                .padding(start = 11.dp, end = 14.dp, top = 10.dp, bottom = 6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = strings.assistantRoleLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ArcCyan
                                )
                                val badgeCode = MultilingualManager.shortLabelForCode(message.languageCode)
                                if (badgeCode != "AUTO") {
                                    Text(
                                        text = badgeCode,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ArcCyanGlow.copy(alpha = 0.85f),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(ArcCyan.copy(alpha = 0.14f))
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                                Text(
                                    text = timeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SteelMuted
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = message.content,
                                style = MaterialTheme.typography.bodyLarge,
                                color = FrostBlue
                            )

                            // Accessible 48.dp touch target action buttons
                            Row(
                                horizontalArrangement = Arrangement.Start,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = onToggleSpeak,
                                    modifier = Modifier.testTag("speak_message_button")
                                ) {
                                    Icon(
                                        imageVector = if (isCurrentlySpeaking) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = stringResource(
                                            if (isCurrentlySpeaking) R.string.cd_stop_voice else R.string.cd_play_voice
                                        ),
                                        tint = if (isCurrentlySpeaking) ArcCyanGlow else SteelMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = onCopy,
                                    modifier = Modifier.testTag("copy_message_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = stringResource(R.string.cd_copy_message),
                                        tint = SteelMuted,
                                        modifier = Modifier.size(16.dp)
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

@Composable
private fun StreamingAssistantBubble(
    text: String,
    strings: JarvisStrings
) {
    val infinite = rememberInfiniteTransition(label = "cursor_blink")
    val cursorAlpha by infinite.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cursor_alpha"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("streaming_message_bubble"),
        horizontalArrangement = Arrangement.Start
    ) {
        Column(
            horizontalAlignment = Alignment.Start,
            modifier = Modifier.widthIn(max = 330.dp)
        ) {
            Surface(
                color = HudSurface.copy(alpha = 0.94f),
                shape = RoundedCornerShape(
                    topStart = 4.dp,
                    topEnd = 18.dp,
                    bottomStart = 18.dp,
                    bottomEnd = 18.dp
                ),
                border = androidx.compose.foundation.BorderStroke(1.dp, ArcCyan.copy(alpha = 0.72f))
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(42.dp)
                            .padding(top = 10.dp)
                            .background(ArcCyanGlow, RoundedCornerShape(2.dp))
                    )
                    Column(
                        modifier = Modifier.padding(start = 11.dp, end = 14.dp, top = 10.dp, bottom = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = strings.assistantRoleLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = ArcCyan
                            )
                            Text(
                                text = strings.statusStreaming,
                                style = MaterialTheme.typography.labelSmall,
                                color = StarkAmber
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = FrostBlue
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .width(10.dp)
                                .height(3.dp)
                                .background(ArcCyanGlow.copy(alpha = cursorAlpha), RoundedCornerShape(2.dp))
                        )
                    }
                }
            }
        }
    }
}

package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.localization.AppLanguage
import com.example.core.localization.ConversationLanguage
import com.example.core.localization.JarvisStrings
import com.example.core.voice.TtsLanguageSupport
import com.example.core.voice.TtsState
import com.example.core.voice.TtsSystemActions
import com.example.data.cloud.CloudSyncStatus
import com.example.data.settings.AiBackendMode
import com.example.data.settings.JarvisSettings
import com.example.ui.MemoryUiState
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.ArcIndigo
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.FrostBlue
import com.example.ui.theme.HudBorder
import com.example.ui.theme.HudSurface
import com.example.ui.theme.HudSurfaceElevated
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ReactorGreen
import com.example.ui.theme.ReactorRed
import com.example.ui.theme.StarkAmber
import com.example.ui.theme.SteelMuted
import com.example.ui.theme.VoidBlack
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    strings: JarvisStrings,
    settings: JarvisSettings,
    ttsState: TtsState,
    savedSessionsCount: Int,
    cloudSessionsCount: Int,
    cloudSyncStatus: CloudSyncStatus,
    isSignedIn: Boolean,
    userDisplayName: String?,
    userEmail: String?,
    memoryState: MemoryUiState,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetVoiceLanguage: (ConversationLanguage) -> Unit,
    onSetAutoSpeak: (Boolean) -> Unit,
    onSetContinuousVoice: (Boolean) -> Unit,
    onSetSpeechRate: (Float) -> Unit,
    onSetSpeechPitch: (Float) -> Unit,
    onTestVoice: () -> Unit,
    onRefreshTts: () -> Unit,
    onSetHaptic: (Boolean) -> Unit,
    onSetEnhancedGlow: (Boolean) -> Unit,
    onSetBackendMode: (AiBackendMode) -> Unit,
    onSetCloudSync: (Boolean) -> Unit,
    onSetUseLongTermMemory: (Boolean) -> Unit,
    onSyncNow: () -> Unit,
    onRetryCloudSync: () -> Unit,
    onRetryMemorySync: () -> Unit,
    onOpenMemoryManager: () -> Unit,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onReplayStartup: () -> Unit,
    onGoToCore: () -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onGoToCore() }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var isMediaMuted by remember { mutableStateOf(TtsSystemActions.isMediaVolumeMuted(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasMicPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                isMediaMuted = TtsSystemActions.isMediaVolumeMuted(context)
                onRefreshTts()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(VoidBlack, DeepObsidian, VoidBlack)
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column {
                Text(
                    text = strings.settingsTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = IceWhite
                )
                Text(
                    text = strings.settingsSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SteelMuted
                )
            }

            val isRu = settings.language == AppLanguage.RUSSIAN
            var showSignOutDialog by remember { mutableStateOf(false) }

            // 0. Google Account & Cloud Sync Card
            SettingsSectionCard(
                title = if (isRu) "АККАУНТ И СИНХРОНИЗАЦИЯ" else "ACCOUNT & CLOUD SYNC",
                icon = Icons.Filled.AccountCircle
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val initial = (userDisplayName?.firstOrNull() ?: userEmail?.firstOrNull() ?: 'G')
                        .uppercaseChar()
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (isSignedIn) ArcCyan.copy(alpha = 0.16f) else HudSurfaceElevated)
                            .border(
                                1.dp,
                                if (isSignedIn) ArcCyan.copy(alpha = 0.55f) else HudBorder,
                                RoundedCornerShape(50)
                            )
                    ) {
                        Text(
                            text = if (isSignedIn) initial.toString() else "?",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isSignedIn) ArcCyan else SteelMuted
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isSignedIn) {
                                userDisplayName?.takeIf { it.isNotBlank() }
                                    ?: if (isRu) "Аккаунт Google" else "Google Account"
                            } else {
                                if (isRu) "Вход не выполнен" else "Not Signed In"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = IceWhite
                        )
                        Text(
                            text = if (isSignedIn) {
                                userEmail?.takeIf { it.isNotBlank() }
                                    ?: if (isRu) "Подключено через Google" else "Connected via Google"
                            } else {
                                if (isRu) "Войдите для облачной синхронизации" else "Sign in for Firestore sync"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = FrostBlue.copy(alpha = 0.85f)
                        )
                    }

                    val statusLabel = if (isSignedIn) {
                        if (isRu) "В СЕТИ" else "SIGNED IN"
                    } else {
                        if (isRu) "ОФЛАЙН" else "GUEST"
                    }
                    val statusColor = if (isSignedIn) ReactorGreen else StarkAmber
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(statusColor.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("account_status_badge")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (isSignedIn) {
                    OutlinedButton(
                        onClick = { showSignOutDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, ReactorRed.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            tint = ReactorRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = if (isRu) "Выйти из аккаунта Google" else "Sign Out",
                            style = MaterialTheme.typography.labelLarge,
                            color = ReactorRed
                        )
                    }
                } else {
                    Button(
                        onClick = onSignIn,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ArcCyan,
                            contentColor = VoidBlack
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_sign_in_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Login,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = if (isRu) "Войти через Google" else "Sign in with Google",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                HorizontalDivider(color = HudBorder.copy(alpha = 0.45f), modifier = Modifier.padding(vertical = 12.dp))

                SettingsToggleRow(
                    title = if (isRu) "Облачная синхронизация диалогов" else "Cloud Conversation Sync",
                    subtitle = if (isRu) {
                        "Локальная история Room всегда доступна офлайн"
                    } else {
                        "Local Room history always stays available offline"
                    },
                    checked = settings.cloudSyncEnabled,
                    onCheckedChange = onSetCloudSync,
                    testTag = "toggle_cloud_sync"
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Live Sync Status Panel
                val syncIcon = when (cloudSyncStatus) {
                    is CloudSyncStatus.Synced -> Icons.Filled.CloudDone
                    is CloudSyncStatus.Syncing -> Icons.Filled.CloudSync
                    is CloudSyncStatus.Error -> Icons.Filled.ErrorOutline
                    is CloudSyncStatus.Disabled -> Icons.Filled.CloudOff
                    is CloudSyncStatus.Idle -> Icons.Filled.CloudQueue
                }
                val syncColor = when (cloudSyncStatus) {
                    is CloudSyncStatus.Synced -> ReactorGreen
                    is CloudSyncStatus.Syncing -> ArcCyan
                    is CloudSyncStatus.Error -> ReactorRed
                    is CloudSyncStatus.Disabled -> SteelMuted
                    is CloudSyncStatus.Idle -> FrostBlue
                }
                val platformLocale = LocalLocale.current.platformLocale
                val syncText = when (cloudSyncStatus) {
                    is CloudSyncStatus.Synced -> {
                        val fmt = SimpleDateFormat("HH:mm", platformLocale)
                            .format(Date(cloudSyncStatus.timestampMs))
                        if (isRu) "Синхронизировано ($fmt) • Локально: $savedSessionsCount | Облако: $cloudSessionsCount"
                        else "Synced ($fmt) • Local: $savedSessionsCount | Cloud: $cloudSessionsCount"
                    }
                    is CloudSyncStatus.Syncing ->
                        if (isRu) "Синхронизация с Cloud Firestore..." else "Syncing with Cloud Firestore..."
                    is CloudSyncStatus.Error -> cloudSyncStatus.message
                    is CloudSyncStatus.Disabled ->
                        if (isRu) "Синхронизация выключена • Только локально ($savedSessionsCount)"
                        else "Sync paused • Offline Room only ($savedSessionsCount local)"
                    is CloudSyncStatus.Idle ->
                        if (isRu) "Готово к синхронизации • Локально: $savedSessionsCount | Облако: $cloudSessionsCount"
                        else "Ready to sync • Local: $savedSessionsCount | Cloud: $cloudSessionsCount"
                }

                Surface(
                    color = syncColor.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, syncColor.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cloud_sync_status_card")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        if (cloudSyncStatus is CloudSyncStatus.Syncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = ArcCyan,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = syncIcon,
                                contentDescription = null,
                                tint = syncColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = syncText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (cloudSyncStatus is CloudSyncStatus.Error) IceWhite else FrostBlue,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = if (cloudSyncStatus is CloudSyncStatus.Error) onRetryCloudSync else onSyncNow,
                        enabled = settings.cloudSyncEnabled && isSignedIn && cloudSyncStatus !is CloudSyncStatus.Syncing,
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (cloudSyncStatus is CloudSyncStatus.Error) StarkAmber.copy(alpha = 0.65f) else HudBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("sync_now_button")
                    ) {
                        Icon(
                            imageVector = if (cloudSyncStatus is CloudSyncStatus.Error) Icons.Filled.Refresh else Icons.Filled.Sync,
                            contentDescription = null,
                            tint = if (cloudSyncStatus is CloudSyncStatus.Error) StarkAmber else ArcCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = when {
                                cloudSyncStatus is CloudSyncStatus.Error ->
                                    if (isRu) "Повторить синхронизацию" else "Retry Cloud Sync"
                                else ->
                                    if (isRu) "Синхронизировать сейчас" else "Sync Local Sessions Now"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (cloudSyncStatus is CloudSyncStatus.Error) StarkAmber else FrostBlue
                        )
                    }
                }
            }

            // 0b. Long-Term Memory Summary Card (opens dedicated MemoryScreen)
            SettingsSectionCard(
                title = if (isRu) "ДОЛГОСРОЧНАЯ ПАМЯТЬ ИИ" else "LONG-TERM AI MEMORY",
                icon = Icons.Filled.Psychology
            ) {
                SettingsToggleRow(
                    title = if (isRu) "Использовать долгосрочную память" else "Use Long-Term Memory",
                    subtitle = if (isRu) {
                        "Передавать сохраненные заметки в контекст Gemini"
                    } else {
                        "Include saved memories as context in Gemini replies"
                    },
                    checked = settings.useLongTermMemory,
                    onCheckedChange = onSetUseLongTermMemory,
                    testTag = "toggle_use_memory"
                )

                Spacer(modifier = Modifier.height(10.dp))

                when (memoryState) {
                    is MemoryUiState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = ArcCyan,
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = if (isRu) "Загрузка памяти..." else "Syncing memory bank...",
                                style = MaterialTheme.typography.bodySmall,
                                color = SteelMuted
                            )
                        }
                    }
                    is MemoryUiState.Error -> {
                        Surface(
                            color = ReactorRed.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, ReactorRed.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp)
                            ) {
                                Text(
                                    text = memoryState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = IceWhite,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = onRetryMemorySync,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(if (isRu) "Повтор" else "Retry", color = ArcCyan)
                                }
                            }
                        }
                    }
                    is MemoryUiState.Success -> {
                        val count = memoryState.items.size
                        Text(
                            text = if (isRu) {
                                "$count записей сохранено. Пароли и токены никогда не сохраняются."
                            } else {
                                "$count memories saved. Passwords and tokens are never stored."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = SteelMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = onOpenMemoryManager,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ArcCyan,
                        contentColor = VoidBlack
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("open_memory_manager_button")
                ) {
                    Text(
                        text = if (isRu) "Управление памятью" else "Open Memory Manager",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (showSignOutDialog) {
                AlertDialog(
                    onDismissRequest = { showSignOutDialog = false },
                    containerColor = HudSurfaceElevated,
                    titleContentColor = IceWhite,
                    textContentColor = FrostBlue,
                    title = { Text(if (isRu) "Выйти из аккаунта?" else "Sign out of Google?") },
                    text = {
                        Text(
                            if (isRu) {
                                "Локальная история Room останется на устройстве, но облачная синхронизация и память будут недоступны до повторного входа."
                            } else {
                                "Your local Room history stays on this device, but cloud sync and memory require signing in again."
                            }
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showSignOutDialog = false
                                onSignOut()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ReactorRed,
                                contentColor = VoidBlack
                            ),
                            modifier = Modifier.testTag("confirm_sign_out_button")
                        ) {
                            Text(if (isRu) "Выйти" else "Sign Out")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showSignOutDialog = false }) {
                            Text(if (isRu) "Отмена" else "Cancel", color = SteelMuted)
                        }
                    }
                )
            }

            // 1. Language Switcher Card
            SettingsSectionCard(title = strings.sectionLanguage, icon = Icons.Filled.Translate) {
                Text(
                    text = strings.languageDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SteelMuted
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AppLanguage.entries.forEach { lang ->
                        val selected = settings.language == lang
                        Surface(
                            onClick = { onSetLanguage(lang) },
                            color = if (selected) ArcCyan.copy(alpha = 0.16f) else DeepObsidian,
                            shape = RoundedCornerShape(14.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) ArcCyan else HudBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .testTag("lang_option_${lang.code}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = lang.shortCode,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) ArcCyan else SteelMuted
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(
                                    text = lang.nativeLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) IceWhite else FrostBlue
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = HudBorder.copy(alpha = 0.45f), modifier = Modifier.padding(vertical = 12.dp))

                Text(
                    text = strings.voiceLanguageTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = IceWhite
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = strings.voiceLanguageSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelMuted
                )
                Spacer(modifier = Modifier.height(10.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ConversationLanguage.selectableLanguages.forEach { lang ->
                        val selected = settings.voiceLanguage == lang
                        val support = if (lang == ConversationLanguage.AUTO) {
                            TtsLanguageSupport.AVAILABLE
                        } else {
                            ttsState.languageSupportMap[lang.code] ?: TtsLanguageSupport.UNKNOWN
                        }
                        val statusDotColor = when (support) {
                            TtsLanguageSupport.AVAILABLE -> ReactorGreen
                            TtsLanguageSupport.MISSING_DATA -> StarkAmber
                            TtsLanguageSupport.NOT_SUPPORTED -> ReactorRed.copy(alpha = 0.8f)
                            TtsLanguageSupport.UNKNOWN -> SteelMuted
                        }
                        Surface(
                            onClick = { onSetVoiceLanguage(lang) },
                            color = if (selected) ArcCyan.copy(alpha = 0.16f) else DeepObsidian,
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) ArcCyan else HudBorder
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("voice_lang_${lang.code}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                if (lang != ConversationLanguage.AUTO) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(statusDotColor)
                                    )
                                }
                                Text(
                                    text = lang.nativeName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) IceWhite else FrostBlue
                                )
                            }
                        }
                    }
                }
            }

            // 2. Voice & Speech Synthesis Card
            SettingsSectionCard(title = strings.sectionVoice, icon = Icons.AutoMirrored.Filled.VolumeUp) {
                SettingsToggleRow(
                    title = strings.autoSpeakTitle,
                    subtitle = strings.autoSpeakSubtitle,
                    checked = settings.autoSpeakResponses,
                    onCheckedChange = onSetAutoSpeak,
                    testTag = "toggle_auto_speak"
                )

                HorizontalDivider(color = HudBorder.copy(alpha = 0.45f), modifier = Modifier.padding(vertical = 10.dp))

                SettingsToggleRow(
                    title = strings.continuousVoiceTitle,
                    subtitle = strings.continuousVoiceSubtitle,
                    checked = settings.continuousVoiceMode,
                    onCheckedChange = onSetContinuousVoice,
                    testTag = "toggle_continuous_voice"
                )

                HorizontalDivider(color = HudBorder.copy(alpha = 0.45f), modifier = Modifier.padding(vertical = 10.dp))

                // Speech rate slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.speechRateTitle, style = MaterialTheme.typography.titleMedium, color = IceWhite)
                    Text(
                        text = String.format(Locale.US, "%.2fx", settings.speechRate),
                        style = MaterialTheme.typography.labelLarge,
                        color = ArcCyan
                    )
                }
                Slider(
                    value = settings.speechRate,
                    onValueChange = onSetSpeechRate,
                    valueRange = 0.7f..1.4f,
                    colors = SliderDefaults.colors(
                        thumbColor = ArcCyan,
                        activeTrackColor = ArcCyan,
                        inactiveTrackColor = HudBorder
                    ),
                    modifier = Modifier.testTag("speech_rate_slider")
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Speech pitch slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.speechPitchTitle, style = MaterialTheme.typography.titleMedium, color = IceWhite)
                    Text(
                        text = String.format(Locale.US, "%.2f", settings.speechPitch),
                        style = MaterialTheme.typography.labelLarge,
                        color = ArcCyan
                    )
                }
                Slider(
                    value = settings.speechPitch,
                    onValueChange = onSetSpeechPitch,
                    valueRange = 0.7f..1.3f,
                    colors = SliderDefaults.colors(
                        thumbColor = ArcCyan,
                        activeTrackColor = ArcCyan,
                        inactiveTrackColor = HudBorder
                    ),
                    modifier = Modifier.testTag("speech_pitch_slider")
                )

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = onTestVoice,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ArcCyan,
                        contentColor = VoidBlack
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("test_voice_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = strings.testVoiceButton,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                HorizontalDivider(color = HudBorder.copy(alpha = 0.45f), modifier = Modifier.padding(vertical = 12.dp))

                // TTS Diagnostics Status Row
                val ttsBadgeText = when {
                    ttsState.isUnavailable -> strings.ttsStatusUnavailable
                    !ttsState.isReady -> strings.ttsStatusInitializing
                    ttsState.missingLanguage != null -> strings.ttsStatusMissingLang
                    else -> strings.ttsStatusReady
                }
                val ttsBadgeColor = when {
                    ttsState.isUnavailable -> ReactorRed
                    !ttsState.isReady -> ArcCyan
                    ttsState.missingLanguage != null -> StarkAmber
                    else -> ReactorGreen
                }
                val ttsDetailMessage = when {
                    ttsState.isUnavailable -> strings.ttsUnavailableMsg
                    ttsState.missingConversationLanguage != null -> "${strings.ttsMissingLangMsg} (${ttsState.missingConversationLanguage.displayName})"
                    ttsState.missingLanguage != null -> strings.ttsMissingLangMsg
                    isMediaMuted -> strings.ttsMutedBanner
                    ttsState.selectedVoiceName != null -> "${strings.voiceVariantLabel}: ${ttsState.selectedVoiceName} (${ttsState.selectedVoiceLocale ?: ""})"
                    ttsState.engineName != null -> "${strings.ttsEnginePrefix}: ${ttsState.engineName}"
                    else -> null
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (isMediaMuted || ttsState.isUnavailable) {
                                Icons.AutoMirrored.Filled.VolumeOff
                            } else {
                                Icons.AutoMirrored.Filled.VolumeUp
                            },
                            contentDescription = null,
                            tint = if (isMediaMuted && !ttsState.isUnavailable && ttsState.missingLanguage == null) {
                                StarkAmber
                            } else {
                                ttsBadgeColor
                            },
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = strings.ttsRowTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = IceWhite
                        )
                    }
                    Text(
                        text = ttsBadgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = ttsBadgeColor,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ttsBadgeColor.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("tts_status_badge")
                    )
                }

                if (ttsDetailMessage != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = ttsDetailMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (ttsState.isUnavailable) ReactorRed else if (ttsState.missingLanguage != null || isMediaMuted) StarkAmber else SteelMuted
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            if (!TtsSystemActions.openTtsSettings(context)) {
                                onToast(strings.ttsSettingsUnavailableMsg)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, HudBorder),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("open_tts_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = null,
                            tint = ArcCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = strings.ttsOpenSettingsButton,
                            style = MaterialTheme.typography.labelMedium,
                            color = FrostBlue
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (ttsState.missingLanguage != null) {
                                if (!TtsSystemActions.installTtsVoiceData(context)) {
                                    onToast(strings.ttsSettingsUnavailableMsg)
                                }
                            } else {
                                onRefreshTts()
                                isMediaMuted = TtsSystemActions.isMediaVolumeMuted(context)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (ttsState.missingLanguage != null) StarkAmber.copy(alpha = 0.65f) else HudBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("tts_secondary_action_button")
                    ) {
                        Icon(
                            imageVector = if (ttsState.missingLanguage != null) Icons.Filled.Download else Icons.Filled.Refresh,
                            contentDescription = null,
                            tint = if (ttsState.missingLanguage != null) StarkAmber else ArcCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = if (ttsState.missingLanguage != null) {
                                strings.ttsInstallVoiceButton
                            } else {
                                strings.ttsRefreshButton
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (ttsState.missingLanguage != null) StarkAmber else FrostBlue
                        )
                    }
                }

                HorizontalDivider(color = HudBorder.copy(alpha = 0.45f), modifier = Modifier.padding(vertical = 12.dp))

                // Mic permission status row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = ArcCyan),
                            onClick = {
                                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.fromParts("package", context.packageName, null)
                                }
                                context.startActivity(intent)
                            }
                        )
                        .padding(vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = null,
                            tint = if (hasMicPermission) ReactorGreen else StarkAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = strings.micPermissionRowTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = IceWhite
                        )
                    }
                    Text(
                        text = if (hasMicPermission) strings.micGrantedBadge else strings.micDeniedBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (hasMicPermission) ReactorGreen else StarkAmber,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background((if (hasMicPermission) ReactorGreen else StarkAmber).copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // 3. HUD & Experience Card
            SettingsSectionCard(title = strings.sectionHud, icon = Icons.Filled.RestartAlt) {
                SettingsToggleRow(
                    title = strings.hapticTitle,
                    subtitle = strings.hapticSubtitle,
                    checked = settings.hapticFeedback,
                    onCheckedChange = onSetHaptic,
                    testTag = "toggle_haptics"
                )
                HorizontalDivider(color = HudBorder.copy(alpha = 0.45f), modifier = Modifier.padding(vertical = 10.dp))
                SettingsToggleRow(
                    title = strings.coreGlowTitle,
                    subtitle = strings.coreGlowSubtitle,
                    checked = settings.enhancedCoreGlow,
                    onCheckedChange = onSetEnhancedGlow,
                    testTag = "toggle_core_glow"
                )
                HorizontalDivider(color = HudBorder.copy(alpha = 0.45f), modifier = Modifier.padding(vertical = 10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = ArcCyan),
                            onClick = onReplayStartup
                        )
                        .padding(vertical = 4.dp)
                        .testTag("replay_startup_button")
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.replayStartupTitle, style = MaterialTheme.typography.titleMedium, color = IceWhite)
                        Text(strings.replayStartupSubtitle, style = MaterialTheme.typography.bodyMedium, color = SteelMuted)
                    }
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = null,
                        tint = ArcCyan
                    )
                }
            }

            // 4. Modular AI Engine Architecture Card
            SettingsSectionCard(title = strings.sectionEngine, icon = Icons.Filled.CloudQueue) {
                EngineOptionTile(
                    title = strings.engineGeminiTitle,
                    description = strings.engineGeminiDesc,
                    badge = strings.engineActiveBadge,
                    badgeColor = ReactorGreen,
                    selected = settings.backendMode == AiBackendMode.GEMINI_AI,
                    onClick = { onSetBackendMode(AiBackendMode.GEMINI_AI) }
                )
                Spacer(modifier = Modifier.height(10.dp))
                EngineOptionTile(
                    title = strings.engineLocalTitle,
                    description = strings.engineLocalDesc,
                    badge = strings.engineOfflineBadge,
                    badgeColor = StarkAmber,
                    selected = settings.backendMode == AiBackendMode.LOCAL_DEMO,
                    onClick = { onSetBackendMode(AiBackendMode.LOCAL_DEMO) }
                )
            }

            // 5. About / Build Telemetry
            SettingsSectionCard(title = strings.sectionAbout, icon = Icons.Filled.Memory) {
                TelemetryRow(strings.aboutVersionLabel, "JARVIS AI v2.1")
                TelemetryRow(strings.aboutStorageLabel, "Room + Firestore + DataStore")
                TelemetryRow(strings.aboutSessionsLabel, savedSessionsCount.toString())
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = strings.aboutArchitectureNote,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SteelMuted
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        color = HudSurface.copy(alpha = 0.9f),
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, HudBorder.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = ArcCyan,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = ArcCyan
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = IceWhite)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = SteelMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = VoidBlack,
                checkedTrackColor = ArcCyan,
                uncheckedThumbColor = SteelMuted,
                uncheckedTrackColor = DeepObsidian,
                uncheckedBorderColor = HudBorder
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun EngineOptionTile(
    title: String,
    description: String,
    badge: String,
    badgeColor: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (selected) HudSurfaceElevated else DeepObsidian,
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) ArcCyan else HudBorder.copy(alpha = 0.7f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = IceWhite,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (selected) badge else "MODULAR",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) badgeColor else SteelMuted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background((if (selected) badgeColor else ArcIndigo).copy(alpha = 0.2f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = SteelMuted
            )
        }
    }
}

@Composable
private fun TelemetryRow(label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = SteelMuted)
        Text(value, style = MaterialTheme.typography.labelMedium, color = FrostBlue)
    }
}

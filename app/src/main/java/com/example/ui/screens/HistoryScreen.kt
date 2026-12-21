package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.localization.JarvisStrings
import com.example.data.cloud.CloudSyncStatus
import com.example.data.local.ConversationEntity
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
import com.example.ui.theme.SteelMuted
import com.example.ui.theme.VoidBlack
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    strings: JarvisStrings,
    conversations: List<ConversationEntity>,
    activeConversationId: Long?,
    onOpenConversation: (Long) -> Unit,
    onDeleteConversation: (Long) -> Unit,
    onClearAll: () -> Unit,
    onGoToCore: () -> Unit,
    cloudSyncStatus: CloudSyncStatus = CloudSyncStatus.Disabled,
    isRu: Boolean = false,
    modifier: Modifier = Modifier
) {
    BackHandler { onGoToCore() }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var pendingDeleteId by remember { mutableStateOf<Long?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }

    val filteredConversations by remember(conversations, searchQuery) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) conversations
            else conversations.filter {
                it.title.lowercase().contains(q) ||
                    it.lastMessagePreview.lowercase().contains(q)
            }
        }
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
            .padding(horizontal = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = strings.historyTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = IceWhite
                    )
                    Text(
                        text = strings.historySubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SteelMuted
                    )
                }

                if (conversations.isNotEmpty()) {
                    IconButton(
                        onClick = { showClearDialog = true },
                        modifier = Modifier.testTag("clear_all_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = strings.historyClearAll,
                            tint = ReactorRed.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Offline Room + Cloud Sync Status Pill
            val (syncIcon, syncTint, syncLabel) = when (cloudSyncStatus) {
                is CloudSyncStatus.Synced -> Triple(
                    Icons.Filled.CloudDone,
                    ReactorGreen,
                    if (isRu) "Room офлайн-копия активна • Облако синхронизировано"
                    else "Available offline (Room) • Cloud synced"
                )
                is CloudSyncStatus.Syncing -> Triple(
                    Icons.Filled.CloudSync,
                    ArcCyan,
                    if (isRu) "Синхронизация с Cloud Firestore..." else "Syncing with Cloud Firestore..."
                )
                is CloudSyncStatus.Error -> Triple(
                    Icons.Filled.ErrorOutline,
                    ReactorRed,
                    if (isRu) "Ошибка облака • Локальная история Room доступна"
                    else "Cloud sync issue • Local Room history available"
                )
                is CloudSyncStatus.Idle -> Triple(
                    Icons.Filled.CloudQueue,
                    FrostBlue,
                    if (isRu) "Доступно офлайн (Room) • Облачная копия готова"
                    else "Available offline (Room) • Cloud backup ready"
                )
                is CloudSyncStatus.Disabled -> Triple(
                    Icons.Filled.CloudOff,
                    SteelMuted,
                    if (isRu) "Только локально (Room офлайн)" else "Local only (Room offline)"
                )
            }
            Surface(
                color = syncTint.copy(alpha = 0.08f),
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, syncTint.copy(alpha = 0.3f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("history_sync_status_banner")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = syncIcon,
                        contentDescription = null,
                        tint = syncTint,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = syncLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = FrostBlue
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Search Field
            if (conversations.isNotEmpty()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = strings.historySearchPlaceholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SteelMuted
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = stringResource(R.string.cd_search_history),
                            tint = ArcCyan
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.cd_clear_search),
                                    tint = SteelMuted
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ArcCyan,
                        unfocusedBorderColor = HudBorder,
                        focusedContainerColor = HudSurface,
                        unfocusedContainerColor = HudSurface.copy(alpha = 0.8f),
                        cursorColor = ArcCyan,
                        focusedTextColor = IceWhite,
                        unfocusedTextColor = IceWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_search_input")
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (conversations.isEmpty()) {
                // Sleek Empty State
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(82.dp)
                                .clip(CircleShape)
                                .background(ArcIndigo.copy(alpha = 0.65f))
                                .border(1.dp, ArcCyan.copy(alpha = 0.4f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = null,
                                tint = ArcCyan,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = strings.historyEmptyTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = IceWhite
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = strings.historyEmptySubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SteelMuted,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = onGoToCore,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ArcCyan,
                                contentColor = VoidBlack
                            ),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("history_start_chat_button")
                        ) {
                            Text(
                                text = strings.historyStartChat,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else if (filteredConversations.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    Text(
                        text = strings.noMatchingResults,
                        style = MaterialTheme.typography.bodyLarge,
                        color = SteelMuted
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filteredConversations, key = { it.id }) { conv ->
                        val isActive = conv.id == activeConversationId
                        ConversationCard(
                            conversation = conv,
                            isActive = isActive,
                            strings = strings,
                            onClick = { onOpenConversation(conv.id) },
                            onDelete = { pendingDeleteId = conv.id }
                        )
                    }
                }
            }
        }
    }

    pendingDeleteId?.let { idToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            containerColor = HudSurfaceElevated,
            titleContentColor = IceWhite,
            textContentColor = FrostBlue,
            title = { Text(strings.historyDeleteDialogTitle) },
            text = { Text(strings.historyDeleteDialogBody) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteConversation(idToDelete)
                        pendingDeleteId = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ReactorRed,
                        contentColor = VoidBlack
                    )
                ) {
                    Text(strings.confirmDelete)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) {
                    Text(strings.cancel, color = SteelMuted)
                }
            }
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = HudSurfaceElevated,
            titleContentColor = IceWhite,
            textContentColor = FrostBlue,
            title = { Text(strings.historyClearDialogTitle) },
            text = { Text(strings.historyClearDialogBody) },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAll()
                        showClearDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ReactorRed,
                        contentColor = VoidBlack
                    )
                ) {
                    Text(strings.confirmDelete)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(strings.cancel, color = SteelMuted)
                }
            }
        )
    }
}

@Composable
private fun ConversationCard(
    conversation: ConversationEntity,
    isActive: Boolean,
    strings: JarvisStrings,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val dateStr = remember(conversation.updatedAt) {
        SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()).format(Date(conversation.updatedAt))
    }

    Surface(
        color = if (isActive) HudSurfaceElevated else HudSurface.copy(alpha = 0.9f),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) ArcCyan else HudBorder.copy(alpha = 0.7f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = ArcCyan),
                onClick = onClick
            )
            .testTag("conversation_card")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isActive) ArcCyan.copy(alpha = 0.18f) else ArcIndigo.copy(alpha = 0.7f))
                    .border(
                        1.dp,
                        if (isActive) ArcCyan.copy(alpha = 0.6f) else HudBorder,
                        RoundedCornerShape(12.dp)
                    )
            ) {
                Icon(
                    imageVector = Icons.Filled.Forum,
                    contentDescription = null,
                    tint = if (isActive) ArcCyan else FrostBlue,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = conversation.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = IceWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = conversation.languageCode.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = ArcCyan,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(ArcCyan.copy(alpha = 0.14f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = conversation.lastMessagePreview.ifBlank { strings.defaultConversationTitle },
                    style = MaterialTheme.typography.bodyMedium,
                    color = SteelMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$dateStr  •  ${conversation.messageCount} ${strings.messagesCountSuffix}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SteelMuted.copy(alpha = 0.85f)
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_conversation_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_conversation),
                    tint = SteelMuted
                )
            }
        }
    }
}

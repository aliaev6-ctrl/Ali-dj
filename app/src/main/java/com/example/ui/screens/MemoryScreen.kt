package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.localization.AppLanguage
import com.example.data.cloud.MemoryCategory
import com.example.data.cloud.MemoryItem
import com.example.data.cloud.MemorySafetyGuard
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
fun MemoryScreen(
    language: AppLanguage,
    useLongTermMemory: Boolean,
    memoryState: MemoryUiState,
    isSavingMemory: Boolean,
    onAddMemory: (String, MemoryCategory) -> Unit,
    onUpdateMemory: (String, String, MemoryCategory) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onRetry: () -> Unit,
    onGoToCore: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onGoToCore() }

    val isRu = language == AppLanguage.RUSSIAN
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilterId by rememberSaveable { mutableStateOf("all") }
    var showEditorDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<MemoryItem?>(null) }
    var pendingDeleteItem by remember { mutableStateOf<MemoryItem?>(null) }

    val allItems = (memoryState as? MemoryUiState.Success)?.items.orEmpty()
    val filteredItems by remember(allItems, searchQuery, selectedFilterId) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            allItems.filter { item ->
                val matchesCategory = selectedFilterId == "all" || item.category == selectedFilterId
                val matchesQuery = q.isEmpty() || item.content.lowercase().contains(q)
                matchesCategory && matchesQuery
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
            .testTag("memory_screen")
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
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = if (isRu) "Банк памяти" else "Memory Bank",
                        style = MaterialTheme.typography.headlineMedium,
                        color = IceWhite
                    )
                    Text(
                        text = when {
                            useLongTermMemory -> if (isRu) {
                                "Активно в контексте Gemini • ${allItems.size}"
                            } else {
                                "Active in Gemini context • ${allItems.size} saved"
                            }
                            else -> if (isRu) {
                                "Пауза — выключено в настройках"
                            } else {
                                "Paused — disabled in Settings"
                            }
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (useLongTermMemory) ReactorGreen else StarkAmber
                    )
                }

                Button(
                    onClick = {
                        editingItem = null
                        showEditorDialog = true
                    },
                    enabled = !isSavingMemory,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ArcCyan,
                        contentColor = VoidBlack
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("memory_add_open_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(
                        text = if (isRu) "Добавить" else "Add",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Privacy guard banner
            Surface(
                color = StarkAmber.copy(alpha = 0.08f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, StarkAmber.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = StarkAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isRu) {
                            "Никогда не сохраняйте пароли, токены, API-ключи или номера карт."
                        } else {
                            "Never store passwords, tokens, API keys, or card numbers."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = FrostBlue
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Search bar & category filters when memories exist
            if (memoryState is MemoryUiState.Success && memoryState.items.isNotEmpty()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = if (isRu) "Поиск по памяти..." else "Search saved memories...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SteelMuted
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = if (isRu) "Поиск" else "Search",
                            tint = ArcCyan
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = if (isRu) "Очистить поиск" else "Clear search",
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
                        .testTag("memory_search_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    FilterChipItem(
                        label = if (isRu) "Все (${allItems.size})" else "All (${allItems.size})",
                        selected = selectedFilterId == "all",
                        onClick = { selectedFilterId = "all" },
                        testTag = "filter_memory_all"
                    )
                    MemoryCategory.entries.forEach { cat ->
                        val count = allItems.count { it.category == cat.id }
                        FilterChipItem(
                            label = "${if (isRu) cat.labelRu else cat.labelEn} ($count)",
                            selected = selectedFilterId == cat.id,
                            onClick = { selectedFilterId = cat.id },
                            testTag = "filter_memory_${cat.id}"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }

            // State Content
            when (memoryState) {
                is MemoryUiState.Loading -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = ArcCyan)
                            Text(
                                text = if (isRu) "Загрузка облачной памяти..." else "Loading cloud memory...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SteelMuted
                            )
                        }
                    }
                }

                is MemoryUiState.Error -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        Surface(
                            color = ReactorRed.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, ReactorRed.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(20.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ErrorOutline,
                                    contentDescription = null,
                                    tint = ReactorRed,
                                    modifier = Modifier.size(34.dp)
                                )
                                Text(
                                    text = if (isRu) "Ошибка Cloud Firestore" else "Cloud Memory Unavailable",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = IceWhite
                                )
                                Text(
                                    text = memoryState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = FrostBlue,
                                    textAlign = TextAlign.Center
                                )
                                OutlinedButton(
                                    onClick = onRetry,
                                    border = BorderStroke(1.dp, ArcCyan),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("retry_memory_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = null,
                                        tint = ArcCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(
                                        text = if (isRu) "Повторить" else "Retry",
                                        color = ArcCyan
                                    )
                                }
                            }
                        }
                    }
                }

                is MemoryUiState.Success -> {
                    if (memoryState.items.isEmpty()) {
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
                                        imageVector = Icons.Filled.Psychology,
                                        contentDescription = null,
                                        tint = ArcCyan,
                                        modifier = Modifier.size(38.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(18.dp))
                                Text(
                                    text = if (isRu) "Память пока пуста" else "No memories saved yet",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = IceWhite
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (isRu) {
                                        "Сохраняйте предпочтения, цели или факты о себе, чтобы JARVIS отвечал точнее."
                                    } else {
                                        "Save preferences, goals, or profile notes so JARVIS tailors every briefing to you."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SteelMuted,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(20.dp))
                                Button(
                                    onClick = {
                                        editingItem = null
                                        showEditorDialog = true
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ArcCyan,
                                        contentColor = VoidBlack
                                    ),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("memory_empty_add_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(
                                        text = if (isRu) "Добавить первую запись" else "Add First Memory",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    } else if (filteredItems.isEmpty()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            Text(
                                text = if (isRu) "Ничего не найдено." else "No matching memories found.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = SteelMuted
                            )
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 18.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(filteredItems, key = { it.id }) { item ->
                                MemoryManagerCard(
                                    item = item,
                                    isRu = isRu,
                                    onEdit = {
                                        editingItem = item
                                        showEditorDialog = true
                                    },
                                    onDelete = { pendingDeleteItem = item }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditorDialog) {
        MemoryEditorDialog(
            initialItem = editingItem,
            isRu = isRu,
            isSaving = isSavingMemory,
            onDismiss = {
                if (!isSavingMemory) {
                    showEditorDialog = false
                    editingItem = null
                }
            },
            onSave = { content, category ->
                val target = editingItem
                if (target == null) {
                    onAddMemory(content, category)
                } else {
                    onUpdateMemory(target.id, content, category)
                }
                showEditorDialog = false
                editingItem = null
            }
        )
    }

    pendingDeleteItem?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDeleteItem = null },
            containerColor = HudSurfaceElevated,
            titleContentColor = IceWhite,
            textContentColor = FrostBlue,
            title = { Text(if (isRu) "Удалить запись памяти?" else "Delete memory?") },
            text = {
                Text(
                    if (isRu) {
                        "Эта запись будет навсегда удалена из вашего облачного банка памяти."
                    } else {
                        "This entry will be permanently removed from your cloud memory bank."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteMemory(item.id)
                        pendingDeleteItem = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ReactorRed,
                        contentColor = VoidBlack
                    ),
                    modifier = Modifier.testTag("confirm_delete_memory_button")
                ) {
                    Text(if (isRu) "Удалить" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteItem = null }) {
                    Text(if (isRu) "Отмена" else "Cancel", color = SteelMuted)
                }
            }
        )
    }
}

@Composable
private fun FilterChipItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        color = if (selected) ArcCyan.copy(alpha = 0.16f) else HudSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) ArcCyan else HudBorder
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) IceWhite else FrostBlue
            )
        }
    }
}

@Composable
private fun MemoryManagerCard(
    item: MemoryItem,
    isRu: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val category = MemoryCategory.fromId(item.category)
    val categoryColor: Color = when (category) {
        MemoryCategory.PREFERENCE -> ArcCyan
        MemoryCategory.PROFILE -> ReactorGreen
        MemoryCategory.GOAL -> StarkAmber
        MemoryCategory.NOTE -> FrostBlue
    }
    val dateStr = remember(item.updatedAt, item.createdAt) {
        val ts = item.updatedAt?.toDate() ?: item.createdAt?.toDate()
        if (ts != null) {
            SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()).format(Date(ts.time))
        } else {
            if (isRu) "Синхронизация..." else "Syncing..."
        }
    }

    Surface(
        color = HudSurface.copy(alpha = 0.92f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, HudBorder.copy(alpha = 0.75f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("memory_item_card")
    ) {
        Column(
            modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 8.dp, end = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = (if (isRu) category.labelRu else category.labelEn).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = categoryColor,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(categoryColor.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
                Text(
                    text = dateStr,
                    style = MaterialTheme.typography.labelSmall,
                    color = SteelMuted,
                    modifier = Modifier.padding(end = 10.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = item.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = IceWhite,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 6.dp)
                )
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_memory_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = if (isRu) "Редактировать запись" else "Edit memory",
                        tint = ArcCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_memory_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = if (isRu) "Удалить запись" else "Delete memory",
                        tint = ReactorRed.copy(alpha = 0.9f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MemoryEditorDialog(
    initialItem: MemoryItem?,
    isRu: Boolean,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, MemoryCategory) -> Unit
) {
    var draft by remember(initialItem) { mutableStateOf(initialItem?.content.orEmpty()) }
    var category by remember(initialItem) {
        mutableStateOf(MemoryCategory.fromId(initialItem?.category ?: MemoryCategory.PREFERENCE.id))
    }
    val isSensitive = remember(draft) { MemorySafetyGuard.looksSensitive(draft) }
    val isEditing = initialItem != null

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HudSurfaceElevated,
        titleContentColor = IceWhite,
        textContentColor = FrostBlue,
        title = {
            Text(
                text = when {
                    isEditing && isRu -> "Редактировать память"
                    isEditing -> "Edit Memory"
                    isRu -> "Новая запись памяти"
                    else -> "New Memory"
                }
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= 500) draft = it },
                    placeholder = {
                        Text(
                            text = if (isRu) {
                                "Например: Предпочитаю краткие ответы"
                            } else {
                                "e.g. Prefer concise executive summaries"
                            },
                            color = SteelMuted
                        )
                    },
                    supportingText = {
                        Text(
                            text = "${draft.length}/500",
                            style = MaterialTheme.typography.labelSmall,
                            color = SteelMuted
                        )
                    },
                    isError = isSensitive,
                    minLines = 2,
                    maxLines = 5,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ArcCyan,
                        unfocusedBorderColor = HudBorder,
                        errorBorderColor = ReactorRed,
                        focusedTextColor = IceWhite,
                        unfocusedTextColor = FrostBlue,
                        cursorColor = ArcCyan,
                        focusedContainerColor = DeepObsidian,
                        unfocusedContainerColor = DeepObsidian
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("memory_editor_input")
                )

                if (isSensitive) {
                    Text(
                        text = if (isRu) {
                            "Обнаружены чувствительные данные. Пароли, токены, API-ключи и номера карт сохранять запрещено."
                        } else {
                            "Sensitive data detected. Passwords, tokens, API keys, and card numbers cannot be stored."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = ReactorRed
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MemoryCategory.entries.forEach { cat ->
                        val selected = category == cat
                        Surface(
                            onClick = { category = cat },
                            color = if (selected) ArcCyan.copy(alpha = 0.16f) else DeepObsidian,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) ArcCyan else HudBorder
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("memory_category_${cat.id}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = if (isRu) cat.labelRu else cat.labelEn,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) IceWhite else FrostBlue
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(draft.trim(), category) },
                enabled = draft.isNotBlank() && !isSensitive && !isSaving,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArcCyan,
                    contentColor = VoidBlack
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("save_memory_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = VoidBlack,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = if (isRu) "Сохранить" else "Save",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(if (isRu) "Отмена" else "Cancel", color = SteelMuted)
            }
        }
    )
}

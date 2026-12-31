package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.OutlinedFlag
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AiEngineSource
import com.example.data.model.AiModelLabelFormatter
import com.example.data.model.JournalChatMessage
import com.example.data.model.JournalEntry
import com.example.data.model.JournalPromptResponse
import com.example.data.model.ReflectionFocus
import com.example.ui.SonderUiState
import com.example.ui.components.MarkdownText

@Composable
internal fun ConversationalEntryEditor(
    entry: JournalEntry,
    state: SonderUiState,
    onBack: () -> Unit,
    onRequestDelete: () -> Unit,
    onSelectReflectionFocus: (ReflectionFocus) -> Unit,
    onSendMessage: (String) -> Unit,
    onSaveManualNote: (String) -> Unit,
    onDownloadNano: () -> Unit,
    onOpenCustomAiSetup: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onShowMessage: (String) -> Unit = {}
) {
    BackHandler(onBack = onBack)

    var composerText by remember(entry.id) { mutableStateOf("") }
    var reportTarget by remember { mutableStateOf<com.example.data.ai.AiReportFormatter.AiReportTarget?>(null) }
    val listState = rememberLazyListState()
    val messages = state.activeEntryMessages
    val isAiEnabled = state.preferences.isAiEnabled

    LaunchedEffect(messages.size, state.streamingReplyText) {
        val total = messages.size + if (state.isStreamingReply) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total)
        }
    }

    val starterPrompts = state.dynamicStarterPrompts

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.ime.exclude(WindowInsets.navigationBars)),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
        ) {
            // Top bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("journal_entry_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to day entries"
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.title.ifBlank { "Guided Reflection" },
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${formatFriendlyDateKey(entry.dateKey, state.todayKey)} · ${state.activeConversationSpeakerLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isAiEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(
                                    onClickLabel = "Open AI Reflection Engine settings",
                                    onClick = onOpenAiSettings
                                )
                                .testTag("conversational_ai_model_link")
                        )
                    }
                    IconButton(
                        onClick = onRequestDelete,
                        modifier = Modifier.testTag("journal_editor_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete journal entry",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }

                // Reflection Focus chips (grayed out when AI is off)
                Column(
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .alpha(if (isAiEnabled) 1f else 0.45f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Reflection Focus · ${state.selectedReflectionFocus.subtitle}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ReflectionFocus.entries, key = { it.name }) { focus ->
                            FilterChip(
                                selected = state.selectedReflectionFocus == focus,
                                enabled = isAiEnabled,
                                onClick = { onSelectReflectionFocus(focus) },
                                label = { Text(focus.label) },
                                modifier = Modifier.testTag("reflection_focus_${focus.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Messages Thread
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!isAiEnabled) {
                    item(key = "ai_disabled_notice") {
                        AiDisabledBannerCard(
                            message = "AI is currently turned off in Settings. You can still read this conversation, or re-enable AI to continue chatting.",
                            onOpenAiSettings = onOpenAiSettings
                        )
                    }
                }

                if (messages.isEmpty() && !state.isStreamingReply) {
                    item(key = "empty_prompts") {
                        Column(
                            modifier = Modifier
                                .padding(vertical = 8.dp)
                                .alpha(if (isAiEnabled) 1f else 0.5f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Start a guided reflection",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${state.preferences.resolvedAiName} reflects with you using this day's temperature checks, feelings & definitions, and contributing factors.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            starterPrompts.forEach { prompt ->
                                com.example.ui.theme.SonderStyledCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = isAiEnabled) { onSendMessage(prompt) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            Icons.Outlined.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = prompt,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                items(messages, key = { it.id }) { message ->
                    JournalBubble(
                        message = message,
                        aiName = state.preferences.resolvedAiName,
                        onOpenAiSettings = onOpenAiSettings,
                        onReportAiMessage = { msg ->
                            val speakerLabel = AiModelLabelFormatter.formatSpeakerLabel(
                                aiName = state.preferences.resolvedAiName,
                                modelLabel = msg.modelLabel,
                                engineSource = msg.engineSource
                            )
                            reportTarget = com.example.data.ai.AiReportFormatter.AiReportTarget(
                                contentType = "Conversational Reply",
                                engineLabel = speakerLabel,
                                promptUsed = msg.promptUsed,
                                sentContextData = msg.sentContextData,
                                aiResponseText = msg.text
                            )
                        }
                    )
                }

                if (state.isStreamingReply) {
                    item(key = "streaming_bubble") {
                        com.example.ui.theme.SonderStyledSubCard(
                            shape = RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp),
                            modifier = Modifier.fillMaxWidth(0.92f)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(12.dp),
                                        strokeWidth = 1.8.dp
                                    )
                                    Text(
                                        text = if (state.streamingSource != null) {
                                            AiModelLabelFormatter.formatSpeakerLabel(
                                                aiName = state.preferences.resolvedAiName,
                                                modelLabel = state.streamingModelLabel,
                                                engineSource = state.streamingSource
                                            )
                                        } else {
                                            "${state.preferences.resolvedAiName} is reflecting…"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clickable(
                                                onClickLabel = "Open AI Reflection Engine settings",
                                                onClick = onOpenAiSettings
                                            )
                                            .testTag("streaming_ai_speaker_link")
                                    )
                                }
                                if (state.streamingReplyText.isBlank()) {
                                    Text(
                                        text = "Listening to your check-ins…",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                } else {
                                    MarkdownText(
                                        markdown = state.streamingReplyText,
                                        baseStyle = MaterialTheme.typography.bodyMedium,
                                        textColor = MaterialTheme.colorScheme.onSurface,
                                        accentColor = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                if (state.journalAiError != null) {
                    item(key = "ai_error_card") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = state.journalAiError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (state.journalSuggestCustomSetup) {
                                        Button(
                                            onClick = onOpenCustomAiSetup,
                                            modifier = Modifier.testTag("journal_configure_custom_ai_button")
                                        ) {
                                            Text("Configure Custom AI")
                                        }
                                    }
                                    if (state.journalSuggestNanoDownload) {
                                        OutlinedButton(onClick = onDownloadNano) {
                                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Download Nano")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Composer Bar (grayed out & disabled when AI is off)
            com.example.ui.theme.SonderStyledSubCard(
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (isAiEnabled) 1f else 0.55f)
            ) {
                Column(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = composerText,
                            onValueChange = { composerText = it },
                            enabled = isAiEnabled,
                            placeholder = {
                                Text(
                                    if (isAiEnabled) {
                                        "Write a thought or reply…"
                                    } else {
                                        "AI is turned off · Re-enable in Settings"
                                    }
                                )
                            },
                            maxLines = 4,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("journal_message_input")
                        )
                        FilledIconButton(
                            onClick = {
                                val text = composerText.trim()
                                if (text.isNotEmpty()) {
                                    composerText = ""
                                    onSendMessage(text)
                                }
                            },
                            enabled = isAiEnabled && composerText.isNotBlank() && !state.isStreamingReply,
                            modifier = Modifier
                                .size(50.dp)
                                .testTag("journal_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send to AI reflection"
                            )
                        }
                    }
                    if (isAiEnabled && composerText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            AssistChip(
                                onClick = {
                                    val text = composerText.trim()
                                    if (text.isNotEmpty()) {
                                        composerText = ""
                                        onSaveManualNote(text)
                                    }
                                },
                                label = { Text("Save as offline note only") },
                                leadingIcon = {
                                    Icon(
                                        Icons.Outlined.EditNote,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                    if (isAiEnabled || messages.any { it.role != "user" && it.engineSource != AiEngineSource.MANUAL }) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = androidx.compose.ui.res.stringResource(com.example.R.string.disclaimer_ai_output),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }
    }

    reportTarget?.let { target ->
        com.example.ui.components.ReportAiContentDialog(
            target = target,
            onDismiss = { reportTarget = null },
            onShowMessage = onShowMessage
        )
    }
}

@Composable
internal fun OpenEndedEntryEditor(
    entry: JournalEntry,
    todayKey: String,
    onSave: (JournalEntry, Boolean) -> Unit,
    onBack: () -> Unit,
    onRequestDelete: () -> Unit
) {
    var title by remember(entry.id) { mutableStateOf(entry.title) }
    var body by remember(entry.id) { mutableStateOf(entry.bodyText) }
    var previewMode by remember(entry.id) { mutableStateOf(false) }

    val hasChanges = title.trim() != entry.title.trim() || body.trim() != entry.bodyText.trim()
    val wordCount = remember(body) {
        body.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }

    fun persistAndBack() {
        if (hasChanges) {
            onSave(entry.copy(title = title.ifBlank { "Open Reflection" }, bodyText = body), false)
        }
        onBack()
    }

    BackHandler(onBack = ::persistAndBack)

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.ime.exclude(WindowInsets.navigationBars)),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = ::persistAndBack,
                    modifier = Modifier.testTag("open_ended_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Save and return to day"
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Open-Ended Entry",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${formatFriendlyDateKey(entry.dateKey, todayKey)} · $wordCount word${if (wordCount == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onRequestDelete,
                    modifier = Modifier.testTag("open_ended_delete_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete entry",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
                FilledTonalButton(
                    onClick = {
                        onSave(entry.copy(title = title.ifBlank { "Open Reflection" }, bodyText = body), true)
                    },
                    modifier = Modifier.testTag("open_ended_save_button")
                ) {
                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save")
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 10.dp,
                    bottom = navBottom + 20.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Entry Title (optional)") },
                        placeholder = { Text("e.g., Quiet thoughts tonight") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_ended_title_input")
                    )
                }

                item {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_ended_mode_toggle")
                    ) {
                        SegmentedButton(
                            selected = !previewMode,
                            onClick = { previewMode = false },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            label = { Text("Write") },
                            modifier = Modifier.testTag("open_ended_write_tab")
                        )
                        SegmentedButton(
                            selected = previewMode,
                            onClick = { previewMode = true },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            label = { Text("Preview") },
                            modifier = Modifier.testTag("open_ended_preview_tab")
                        )
                    }
                }

                item {
                    if (previewMode) {
                        com.example.ui.theme.SonderStyledCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_ended_markdown_preview")
                        ) {
                            Box(modifier = Modifier.padding(16.dp)) {
                                if (body.isBlank()) {
                                    Text(
                                        text = "Nothing to preview yet. Switch to Write and try **bold**, *italic*, - bullets, or headings.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    MarkdownText(
                                        markdown = body,
                                        baseStyle = MaterialTheme.typography.bodyMedium,
                                        textColor = MaterialTheme.colorScheme.onSurface,
                                        accentColor = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = body,
                            onValueChange = { body = it },
                            label = { Text("Write freely (Markdown supported)") },
                            placeholder = {
                                Text("Let out whatever you're feeling, noticing, or carrying right now—Markdown like **bold**, *italic*, and lists is supported…")
                            },
                            minLines = 12,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_ended_body_input")
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
internal fun PromptBasedEntryEditor(
    entry: JournalEntry,
    state: SonderUiState,
    onSave: (JournalEntry, Boolean) -> Unit,
    onBack: () -> Unit,
    onRequestDelete: () -> Unit
) {
    var title by remember(entry.id) { mutableStateOf(entry.title) }
    var promptResponses by remember(entry.id) { mutableStateOf(entry.promptResponses) }
    var previewMode by remember(entry.id) { mutableStateOf(false) }

    val categoryGroups = remember(entry.dateKey, state.allCheckIns, state.allDailyEntries) {
        state.promptGroupsForDate(entry.dateKey)
    }
    val expandedCategories = remember(entry.id, categoryGroups.size) {
        mutableStateMapOf<String, Boolean>().apply {
            categoryGroups.forEachIndexed { idx, group ->
                // Expand the smart Recommended category by default when check-in data exists;
                // otherwise expand the first category so the user sees prompts immediately.
                put(group.id, group.isRecommended || (categoryGroups.none { it.isRecommended } && idx == 0))
            }
        }
    }

    val hasChanges = title.trim() != entry.title.trim() || promptResponses != entry.promptResponses

    fun persistAndBack() {
        if (hasChanges) {
            onSave(
                entry.copy(
                    title = title.ifBlank { "Prompted Reflection" },
                    promptResponses = promptResponses
                ),
                false
            )
        }
        onBack()
    }

    BackHandler(onBack = ::persistAndBack)

    val selectedPromptIds = remember(promptResponses) {
        promptResponses.map { it.promptId }.toSet()
    }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.ime.exclude(WindowInsets.navigationBars)),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = ::persistAndBack,
                    modifier = Modifier.testTag("prompt_based_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Save and return to day"
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Prompt-Based Entry",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${formatFriendlyDateKey(entry.dateKey, state.todayKey)} · ${promptResponses.size} prompt${if (promptResponses.size == 1) "" else "s"} added",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onRequestDelete,
                    modifier = Modifier.testTag("prompt_based_delete_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete entry",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
                FilledTonalButton(
                    onClick = {
                        onSave(
                            entry.copy(
                                title = title.ifBlank { "Prompted Reflection" },
                                promptResponses = promptResponses
                            ),
                            true
                        )
                    },
                    modifier = Modifier.testTag("prompt_based_save_button")
                ) {
                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save")
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 10.dp,
                    bottom = navBottom + 20.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Entry Title (optional)") },
                        placeholder = { Text("e.g., Evening prompts") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("prompt_based_title_input")
                    )
                }

                // Selected Prompts Section (User answers each selected prompt)
                if (promptResponses.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Your Selected Prompts (${promptResponses.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("prompt_based_mode_toggle")
                        ) {
                            SegmentedButton(
                                selected = !previewMode,
                                onClick = { previewMode = false },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                label = { Text("Write") },
                                modifier = Modifier.testTag("prompt_based_write_tab")
                            )
                            SegmentedButton(
                                selected = previewMode,
                                onClick = { previewMode = true },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                label = { Text("Preview") },
                                modifier = Modifier.testTag("prompt_based_preview_tab")
                            )
                        }
                    }

                    items(promptResponses, key = { it.promptId }) { response ->
                        com.example.ui.theme.SonderStyledCard(
                            accented = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("selected_prompt_card_${response.promptId}")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = response.category,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = response.promptText,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            promptResponses = promptResponses.filterNot { it.promptId == response.promptId }
                                        },
                                        modifier = Modifier.testTag("remove_prompt_${response.promptId}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remove prompt",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                if (previewMode) {
                                    com.example.ui.theme.SonderStyledSubCard(modifier = Modifier.fillMaxWidth()) {
                                        Box(modifier = Modifier.padding(12.dp)) {
                                            if (response.answerText.isBlank()) {
                                                Text(
                                                    text = "No response yet.",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            } else {
                                                MarkdownText(
                                                    markdown = response.answerText,
                                                    baseStyle = MaterialTheme.typography.bodyMedium,
                                                    textColor = MaterialTheme.colorScheme.onSurface,
                                                    accentColor = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    OutlinedTextField(
                                        value = response.answerText,
                                        onValueChange = { updatedText ->
                                            promptResponses = promptResponses.map { item ->
                                                if (item.promptId == response.promptId) {
                                                    item.copy(answerText = updatedText)
                                                } else item
                                            }
                                        },
                                        placeholder = { Text("Write your reflection here (Markdown supported)…") },
                                        minLines = 3,
                                        maxLines = 10,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("prompt_answer_input_${response.promptId}")
                                    )
                                }
                            }
                        }
                    }
                } else {
                    item {
                        com.example.ui.theme.SonderStyledSubCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Outlined.Lightbulb,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Pick one or more prompts from the categories below to add them to this entry and write your reflections.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Expandable Prompt Library
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Browse & Add Prompts",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Tap any prompt to add or remove it from this entry. Works 100% offline with zero AI required.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(categoryGroups, key = { it.id }) { group ->
                    val isExpanded = expandedCategories[group.id] == true
                    val selectedInGroup = group.prompts.count { it.id in selectedPromptIds }
                    com.example.ui.theme.SonderStyledCard(
                        accented = group.isRecommended,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("prompt_category_${group.id}")
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        expandedCategories[group.id] = !isExpanded
                                    }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (group.isRecommended) {
                                            Icon(
                                                Icons.Outlined.AutoAwesome,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Text(
                                            text = group.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Text(
                                        text = if (selectedInGroup > 0) {
                                            "${group.subtitle} · $selectedInGroup added"
                                        } else {
                                            group.subtitle
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (isExpanded) "Collapse ${group.title}" else "Expand ${group.title}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            AnimatedVisibility(visible = isExpanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    group.prompts.forEach { prompt ->
                                        val isAdded = prompt.id in selectedPromptIds
                                        com.example.ui.theme.SonderStyledSubCard(
                                            accented = isAdded,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    promptResponses = if (isAdded) {
                                                        promptResponses.filterNot { it.promptId == prompt.id }
                                                    } else {
                                                        promptResponses + JournalPromptResponse(
                                                            promptId = prompt.id,
                                                            category = prompt.categoryTitle,
                                                            promptText = prompt.text,
                                                            answerText = ""
                                                        )
                                                    }
                                                }
                                                .testTag("prompt_option_${prompt.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isAdded) Icons.Default.Check else Icons.Default.Add,
                                                    contentDescription = if (isAdded) "Added" else "Add prompt",
                                                    tint = if (isAdded) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = prompt.text,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
internal fun AiDisabledBannerCard(
    message: String,
    onOpenAiSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    com.example.ui.theme.SonderStyledSubCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Block,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "AI Features Turned Off",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(
                onClick = onOpenAiSettings,
                modifier = Modifier.testTag("enable_ai_shortcut_button")
            ) {
                Text("Enable AI")
            }
        }
    }
}

@Composable
private fun JournalBubble(
    message: JournalChatMessage,
    aiName: String,
    onOpenAiSettings: () -> Unit,
    onReportAiMessage: (JournalChatMessage) -> Unit = {}
) {
    val isUser = message.role == "user"
    val isReportableAi = !isUser && message.engineSource != AiEngineSource.MANUAL
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        com.example.ui.theme.SonderStyledSubCard(
            shape = if (isUser) {
                RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp)
            } else {
                RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp)
            },
            accented = isUser,
            modifier = Modifier.fillMaxWidth(0.88f)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (!isUser) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = AiModelLabelFormatter.formatSpeakerLabel(
                                aiName = aiName,
                                modelLabel = message.modelLabel,
                                engineSource = message.engineSource
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clickable(
                                    onClickLabel = "Open AI Reflection Engine settings",
                                    onClick = onOpenAiSettings
                                )
                                .testTag("journal_bubble_ai_link_${message.id}")
                        )
                        if (isReportableAi) {
                            IconButton(
                                onClick = { onReportAiMessage(message) },
                                modifier = Modifier
                                    .size(28.dp)
                                    .testTag("journal_bubble_report_flag_${message.id}")
                            ) {
                                Icon(
                                    imageVector = androidx.compose.material.icons.Icons.Outlined.OutlinedFlag,
                                    contentDescription = "Report AI response",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                } else if (message.engineSource == AiEngineSource.MANUAL) {
                    Text(
                        text = "You",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                    )
                }
                MarkdownText(
                    markdown = message.text,
                    baseStyle = MaterialTheme.typography.bodyMedium,
                    textColor = if (isUser) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    accentColor = if (isUser) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    codeBackground = if (isUser) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f)
                    },
                    quoteBarColor = if (isUser) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                    },
                    quoteBackground = if (isUser) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.08f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.35f)
                    }
                )
            }
        }
    }
}

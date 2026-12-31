package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.OutlinedFlag
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.markdown.MarkdownParser
import com.example.data.model.AppUiStyle
import com.example.data.model.JournalEntry
import com.example.data.model.JournalStyle
import com.example.data.model.MoodSmiley
import com.example.data.model.ReflectionFocus
import com.example.ui.SonderUiState
import com.example.ui.components.MarkdownText
import com.example.ui.components.SmileyFaceBadge
import com.example.ui.theme.GlassOpticalBackdropLayer
import com.example.ui.theme.LocalAmbientBackdropState
import com.example.ui.theme.LocalAppUiStyle
import com.example.ui.theme.LocalGlassStyleConfig
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalIsPowerSaveMode
import com.example.ui.theme.LocalIsTrueBlackAmoled
import com.example.ui.theme.LocalUiStyleMetrics
import com.example.ui.theme.SonderGlassBackdropHost
import com.example.ui.theme.rememberGlassRimBrush
import com.example.ui.theme.rememberStyledModalContainerColor
import java.text.SimpleDateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import com.example.ui.components.PredictiveBackOverlayContainer
import com.example.ui.components.SonderFloatingNavBottomClearance
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

@Composable
fun JournalScreen(
    state: SonderUiState,
    onOpenArchive: () -> Unit,
    onOpenDate: (String) -> Unit,
    onOpenEntry: (entryId: String, dateKey: String) -> Unit,
    onCloseEntry: () -> Unit,
    onCreateEntry: (dateKey: String, style: JournalStyle) -> Unit,
    onUpdateEntry: (JournalEntry, Boolean) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onSelectReflectionFocus: (ReflectionFocus) -> Unit,
    onSendMessage: (entryId: String, dateKey: String, text: String) -> Unit,
    onSaveManualNote: (entryId: String, dateKey: String, text: String) -> Unit,
    onGenerateDayTakeaway: (String) -> Unit,
    onDownloadNano: () -> Unit,
    onOpenCustomAiSetup: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onShowMessage: (String) -> Unit = {},
    archiveListState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    var pendingDeleteEntry by remember { mutableStateOf<JournalEntry?>(null) }
    var newEntryModalDateKey by remember { mutableStateOf<String?>(null) }
    val dayListStates = remember { mutableMapOf<String, LazyListState>() }

    val activeEntry = state.activeJournalEntry
    val selectedDateKey = state.selectedJournalDateKey
    val isGlass = LocalAppUiStyle.current.isGlassStyle

    Box(modifier = modifier.fillMaxSize()) {
        // Always keep Archive mounted beneath Day Detail / Entry Editors so scroll offset is retained and visible on Predictive Back peek
        JournalDaysArchiveView(
            state = state,
            listState = archiveListState,
            onOpenDate = onOpenDate,
            onCreateNewEntry = { newEntryModalDateKey = state.todayKey },
            onOpenAiSettings = onOpenAiSettings
        )

        if (selectedDateKey != null) {
            val dayState = dayListStates.getOrPut(selectedDateKey) { LazyListState() }
            PredictiveBackOverlayContainer(
                enabled = activeEntry == null,
                onBack = onOpenArchive
            ) {
                SonderGlassBackdropHost(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(if (isGlass) Color.Transparent else MaterialTheme.colorScheme.background)
                    ) {
                        JournalDayDetailView(
                            dateKey = selectedDateKey,
                            state = state,
                            listState = dayState,
                            onBack = onOpenArchive,
                            onOpenEntry = { entry -> onOpenEntry(entry.id, entry.dateKey) },
                            onAddEntryForDate = { newEntryModalDateKey = selectedDateKey },
                            onRequestDeleteEntry = { entry -> pendingDeleteEntry = entry },
                            onGenerateDayTakeaway = { onGenerateDayTakeaway(selectedDateKey) },
                            onOpenAiSettings = onOpenAiSettings,
                            onShowMessage = onShowMessage
                        )
                    }
                }
            }
        }

        if (activeEntry != null) {
            PredictiveBackOverlayContainer(
                enabled = false, // Editors manage draft-saving BackHandler directly
                onBack = onCloseEntry
            ) {
                SonderGlassBackdropHost(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(if (isGlass) Color.Transparent else MaterialTheme.colorScheme.background)
                    ) {
                        when (activeEntry.style) {
                            JournalStyle.CONVERSATIONAL -> ConversationalEntryEditor(
                                entry = activeEntry,
                                state = state,
                                onBack = onCloseEntry,
                                onRequestDelete = { pendingDeleteEntry = activeEntry },
                                onSelectReflectionFocus = onSelectReflectionFocus,
                                onSendMessage = { text -> onSendMessage(activeEntry.id, activeEntry.dateKey, text) },
                                onSaveManualNote = { text -> onSaveManualNote(activeEntry.id, activeEntry.dateKey, text) },
                                onDownloadNano = onDownloadNano,
                                onOpenCustomAiSetup = onOpenCustomAiSetup,
                                onOpenAiSettings = onOpenAiSettings,
                                onShowMessage = onShowMessage
                            )
                            JournalStyle.OPEN_ENDED -> OpenEndedEntryEditor(
                                entry = activeEntry,
                                todayKey = state.todayKey,
                                onSave = onUpdateEntry,
                                onBack = onCloseEntry,
                                onRequestDelete = { pendingDeleteEntry = activeEntry }
                            )
                            JournalStyle.PROMPT_BASED -> PromptBasedEntryEditor(
                                entry = activeEntry,
                                state = state,
                                onSave = onUpdateEntry,
                                onBack = onCloseEntry,
                                onRequestDelete = { pendingDeleteEntry = activeEntry }
                            )
                        }
                    }
                }
            }
        }
    }

    // New Journal Entry Dialog (Date selector + 3 Journaling Styles)
    newEntryModalDateKey?.let { initialDateKey ->
        NewJournalEntryDialog(
            initialDateKey = initialDateKey,
            todayKey = state.todayKey,
            isAiEnabled = state.preferences.isAiEnabled,
            onSelectStyle = { pickedDateKey, style ->
                newEntryModalDateKey = null
                onCreateEntry(pickedDateKey, style)
            },
            onOpenAiSettings = {
                newEntryModalDateKey = null
                onOpenAiSettings()
            },
            onDismiss = { newEntryModalDateKey = null }
        )
    }

    // Delete Entry Confirmation Dialog
    pendingDeleteEntry?.let { target ->
        val (modalColor, dialogBorder, cornerRadius, tonalElevation) = rememberJournalDialogChrome()
        Dialog(
            onDismissRequest = { pendingDeleteEntry = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(cornerRadius),
                color = modalColor,
                tonalElevation = tonalElevation,
                border = dialogBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .padding(horizontal = 24.dp)
                    .testTag("delete_journal_entry_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Delete Journal Entry?",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Are you sure you want to permanently delete \"${target.title.ifBlank { target.style.label }}\"? This cannot be undone.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { pendingDeleteEntry = null }) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val id = target.id
                                pendingDeleteEntry = null
                                onDeleteEntry(id)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            ),
                            modifier = Modifier.testTag("confirm_delete_journal_entry_button")
                        ) {
                            Text("Delete")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun JournalDaysArchiveView(
    state: SonderUiState,
    listState: LazyListState = rememberLazyListState(),
    onOpenDate: (String) -> Unit,
    onCreateNewEntry: () -> Unit,
    onOpenAiSettings: () -> Unit
) {
    val dates = state.journalEntryDates
    val entriesByDate = remember(state.allJournalEntries) {
        state.allJournalEntries.groupBy { it.dateKey }
    }
    val dailyByDate = remember(state.allDailyEntries) {
        state.allDailyEntries.associateBy { it.dateKey }
    }
    val checksByDate = remember(state.allCheckIns) {
        state.allCheckIns.groupBy { it.dateKey }
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = statusTop + 20.dp,
                bottom = navBottom + SonderFloatingNavBottomClearance + 72.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Journal",
                            style = MaterialTheme.typography.headlineLarge
                        )
                        com.example.ui.theme.SonderStyledSubCard(
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(
                                    onClickLabel = "Open AI Reflection Engine settings",
                                    onClick = onOpenAiSettings
                                )
                                .testTag("journal_ai_status_pill")
                        ) {
                            Text(
                                text = state.activeAiBadgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state.preferences.isAiEnabled) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    Text(
                        text = if (dates.isEmpty()) {
                            "Choose Conversational, Open-Ended, or Prompt-Based journaling anytime."
                        } else {
                            "${dates.size} day${if (dates.size == 1) "" else "s"} · ${state.allJournalEntries.size} total ${if (state.allJournalEntries.size == 1) "entry" else "entries"}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (dates.isEmpty()) {
                item {
                    com.example.ui.theme.SonderStyledCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoStories,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Your journal archive is empty",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Days with journal entries will appear here. Start an Open-Ended note, pick tailored Prompts, or reflect in a Conversational AI chat.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = onCreateNewEntry,
                                modifier = Modifier.testTag("journal_empty_add_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add First Journal Entry")
                            }
                        }
                    }
                }
            } else {
                items(dates, key = { it }) { dateKey ->
                    val dayEntries = entriesByDate[dateKey].orEmpty().sortedByDescending { it.createdAtMillis }
                    val dayDaily = dailyByDate[dateKey]
                    val dayChecks = checksByDate[dateKey].orEmpty()
                    val moodLevel = dayDaily?.overallMoodLevel
                        ?: dayChecks.lastOrNull()?.moodLevel
                    val styles = dayEntries.map { it.style }.distinct()
                    val previewText = dayDaily?.aiSummary?.takeIf { it.isNotBlank() }?.let {
                        MarkdownParser.plainTextPreview(it)
                    } ?: buildEntryPreview(dayEntries.first(), state.messagesByEntryId[dayEntries.first().id].orEmpty())

                    com.example.ui.theme.SonderStyledCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenDate(dateKey) }
                            .testTag("journal_day_card_$dateKey")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (moodLevel != null) {
                                    SmileyFaceBadge(level = moodLevel, size = 38.dp)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = formatFriendlyDateKey(dateKey, state.todayKey),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = buildString {
                                            append("${dayEntries.size} ${if (dayEntries.size == 1) "entry" else "entries"}")
                                            if (dayChecks.isNotEmpty()) {
                                                append(" · ${dayChecks.size} temp check${if (dayChecks.size == 1) "" else "s"}")
                                            }
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Open entries for $dateKey",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                styles.forEach { style ->
                                    JournalStylePill(style = style)
                                }
                                if (!dayDaily?.aiSummary.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                                    ) {
                                        Text(
                                            text = "Takeaway Saved",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            if (previewText.isNotBlank()) {
                                Text(
                                    text = previewText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        JournalStyledExtendedFab(
            label = "New Entry",
            onClick = onCreateNewEntry,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = SonderFloatingNavBottomClearance + 4.dp)
                .testTag("journal_new_entry_fab")
        )
    }
}

@Composable
private fun JournalDayDetailView(
    dateKey: String,
    state: SonderUiState,
    listState: LazyListState = rememberLazyListState(),
    onBack: () -> Unit,
    onOpenEntry: (JournalEntry) -> Unit,
    onAddEntryForDate: () -> Unit,
    onRequestDeleteEntry: (JournalEntry) -> Unit,
    onGenerateDayTakeaway: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onShowMessage: (String) -> Unit = {}
) {
    val overlayHandlesBack = com.example.ui.components.LocalOverlayHandlesBack.current
    if (!overlayHandlesBack) {
        BackHandler(onBack = onBack)
    }

    var reportTakeawayTarget by remember { mutableStateOf<com.example.data.ai.AiReportFormatter.AiReportTarget?>(null) }
    val dayDaily = state.allDailyEntries.firstOrNull { it.dateKey == dateKey }
    val dayChecks = state.allCheckIns.filter { it.dateKey == dateKey }
    val dayEntries = state.allJournalEntries
        .filter { it.dateKey == dateKey }
        .sortedByDescending { it.createdAtMillis }
    val isAiEnabled = state.preferences.isAiEnabled
    val hasTakeaway = !dayDaily?.aiSummary.isNullOrBlank()
    val hasDayContent = dayEntries.isNotEmpty() || dayChecks.isNotEmpty() || dayDaily != null
    val timeFmt = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = statusTop + 12.dp,
                bottom = navBottom + SonderFloatingNavBottomClearance + 72.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("journal_day_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to journal days"
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = formatFriendlyDateKey(dateKey, state.todayKey),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${dayEntries.size} ${if (dayEntries.size == 1) "entry" else "entries"} · ${dayChecks.size} temp check${if (dayChecks.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Day Mood Context & Repeatable AI Takeaway Card
            item {
                com.example.ui.theme.SonderStyledCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val moodLvl = dayDaily?.overallMoodLevel ?: dayChecks.lastOrNull()?.moodLevel
                            if (moodLvl != null) {
                                SmileyFaceBadge(level = moodLvl, size = 38.dp)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (dayDaily != null) {
                                        "Overall Mood: ${MoodSmiley.fromLevel(dayDaily.overallMoodLevel).label} (${dayDaily.overallMoodLevel}/5)"
                                    } else if (dayChecks.isNotEmpty()) {
                                        "${dayChecks.size} Temperature Check${if (dayChecks.size == 1) "" else "s"} Logged"
                                    } else {
                                        "Day Summary & Takeaway"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                val feelings = (dayDaily?.overallFeelings.orEmpty() + dayChecks.flatMap { it.feelings }).distinct()
                                if (feelings.isNotEmpty()) {
                                    Text(
                                        text = "Feelings: ${feelings.take(8).joinToString(", ")}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (hasTakeaway) {
                            com.example.ui.theme.SonderStyledSubCard(
                                accented = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("journal_day_saved_takeaway_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Day Reflection Takeaway",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                val daily = dayDaily!!
                                                val source = daily.aiSummaryEngineSource?.let {
                                                    com.example.data.model.AiEngineSource.fromName(it)
                                                } ?: com.example.data.model.AiEngineSource.CUSTOM_BYOK
                                                val modelLbl = daily.aiSummaryModelLabel.orEmpty()
                                                reportTakeawayTarget = com.example.data.ai.AiReportFormatter.AiReportTarget(
                                                    contentType = "Day Reflection Takeaway",
                                                    engineLabel = com.example.data.model.AiModelLabelFormatter.formatSpeakerLabel(
                                                        aiName = state.preferences.resolvedAiName,
                                                        modelLabel = modelLbl,
                                                        engineSource = source
                                                    ),
                                                    promptUsed = daily.aiSummaryPromptUsed,
                                                    sentContextData = daily.aiSummarySentData,
                                                    aiResponseText = daily.aiSummary
                                                )
                                            },
                                            modifier = Modifier
                                                .size(28.dp)
                                                .testTag("journal_takeaway_report_flag")
                                        ) {
                                            Icon(
                                                imageVector = androidx.compose.material.icons.Icons.Outlined.OutlinedFlag,
                                                contentDescription = "Report AI takeaway",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    MarkdownText(
                                        markdown = dayDaily!!.aiSummary,
                                        baseStyle = MaterialTheme.typography.bodySmall,
                                        textColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        accentColor = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = androidx.compose.ui.res.stringResource(com.example.R.string.disclaimer_ai_output),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }

                        reportTakeawayTarget?.let { target ->
                            com.example.ui.components.ReportAiContentDialog(
                                target = target,
                                onDismiss = { reportTakeawayTarget = null },
                                onShowMessage = onShowMessage
                            )
                        }

                        // Save / Update Takeaway button (never locked out after first save; grayed out when AI is off)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (isAiEnabled) 1f else 0.55f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onGenerateDayTakeaway,
                                enabled = isAiEnabled && hasDayContent && !state.isGeneratingSummary && !state.isStreamingReply,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("journal_save_summary_button")
                            ) {
                                if (state.isGeneratingSummary) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Synthesizing day's entries…")
                                } else {
                                    Icon(
                                        Icons.Outlined.BookmarkAdded,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(if (hasTakeaway) "Update Takeaway" else "Save Takeaway")
                                }
                            }

                            if (!isAiEnabled) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "AI is disabled. Re-enable AI to summarize this day's entries.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = onOpenAiSettings) {
                                        Text("Enable AI")
                                    }
                                }
                            } else {
                                Text(
                                    text = if (hasTakeaway) {
                                        "Synthesizes all entries for this day—tap Update Takeaway anytime you add, edit, or delete entries."
                                    } else {
                                        "Summarizes all journal entries and check-ins recorded on this date."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (dayEntries.isEmpty()) {
                item {
                    com.example.ui.theme.SonderStyledCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "No entries on this day yet",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Add an Open-Ended, Prompt-Based, or Conversational journal entry for this date.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = onAddEntryForDate,
                                modifier = Modifier.testTag("day_empty_add_entry_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Entry")
                            }
                        }
                    }
                }
            } else {
                items(dayEntries, key = { it.id }) { entry ->
                    val msgs = state.messagesByEntryId[entry.id].orEmpty()
                    val preview = buildEntryPreview(entry, msgs)
                    com.example.ui.theme.SonderStyledCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenEntry(entry) }
                            .testTag("journal_entry_card_${entry.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        JournalStylePill(style = entry.style)
                                        Text(
                                            text = timeFmt.format(Date(entry.createdAtMillis)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = entry.title.ifBlank { entry.style.label },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { onRequestDeleteEntry(entry) },
                                    modifier = Modifier.testTag("delete_journal_entry_${entry.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete ${entry.title}",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (preview.isNotBlank()) {
                                Text(
                                    text = preview,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Text(
                                    text = "Tap to open and write…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        JournalStyledExtendedFab(
            label = "Add Entry",
            onClick = onAddEntryForDate,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = SonderFloatingNavBottomClearance + 4.dp)
                .testTag("journal_day_add_entry_fab")
        )
    }
}

private data class JournalDialogChrome(
    val containerColor: Color,
    val border: BorderStroke?,
    val cornerRadius: androidx.compose.ui.unit.Dp,
    val tonalElevation: androidx.compose.ui.unit.Dp
)

@Composable
private fun rememberJournalDialogChrome(): JournalDialogChrome {
    val activeStyle = LocalAppUiStyle.current
    val glassConfig = LocalGlassStyleConfig.current.clamped()
    val metrics = LocalUiStyleMetrics.current
    val isDark = LocalIsDarkTheme.current
    val modalColor = rememberStyledModalContainerColor()
    val rimBrush = rememberGlassRimBrush(activeStyle, glassConfig, isDark)
    val dialogBorder = when {
        activeStyle.isGlassStyle -> BorderStroke(
            width = if (activeStyle == AppUiStyle.LIQUID_GLASS) 1.25.dp else 1.dp,
            brush = rimBrush
        )
        activeStyle == AppUiStyle.ONE_UI -> null
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }
    return JournalDialogChrome(
        containerColor = modalColor,
        border = dialogBorder,
        cornerRadius = metrics.cardCornerRadius,
        tonalElevation = if (activeStyle.isGlassStyle) 0.dp else 6.dp
    )
}

@Composable
private fun JournalStyledExtendedFab(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeStyle = LocalAppUiStyle.current
    val glassConfig = LocalGlassStyleConfig.current.clamped()
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val trueBlack = LocalIsTrueBlackAmoled.current
    val powerSave = LocalIsPowerSaveMode.current
    val ambientBackdrop = LocalAmbientBackdropState.current

    when (activeStyle) {
        AppUiStyle.MATERIAL_3 -> {
            val shape = RoundedCornerShape(16.dp)
            Surface(
                onClick = onClick,
                shape = shape,
                color = scheme.primaryContainer,
                contentColor = scheme.onPrimaryContainer,
                border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.22f)),
                tonalElevation = 3.dp,
                shadowElevation = if (trueBlack) 0.dp else 6.dp,
                modifier = modifier.heightIn(min = 56.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        AppUiStyle.ONE_UI -> {
            val pillShape = RoundedCornerShape(999.dp)
            Surface(
                onClick = onClick,
                shape = pillShape,
                color = if (trueBlack) scheme.primaryContainer.copy(alpha = 0.90f) else scheme.primaryContainer,
                contentColor = scheme.onPrimaryContainer,
                border = null,
                tonalElevation = 0.dp,
                shadowElevation = if (isDark) 0.dp else 2.dp,
                modifier = modifier.heightIn(min = 56.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        AppUiStyle.FROSTED_GLASS,
        AppUiStyle.LIQUID_GLASS -> {
            val isLiquid = activeStyle == AppUiStyle.LIQUID_GLASS
            val pillCornerDp = 28.dp
            val pillShape = RoundedCornerShape(999.dp)
            val rimBrush = rememberGlassRimBrush(activeStyle, glassConfig, isDark)
            var originInRoot by remember { mutableStateOf(Offset.Zero) }
            var sizePx by remember { mutableStateOf(IntSize.Zero) }
            val elevation = when {
                trueBlack -> 0.dp
                isLiquid -> if (isDark) 10.dp else 14.dp
                else -> if (isDark) 6.dp else 10.dp
            }
            val fg = if (isDark) Color.White else scheme.onPrimaryContainer

            Box(
                modifier = modifier
                    .heightIn(min = 56.dp)
                    .shadow(
                        elevation = elevation,
                        shape = pillShape,
                        clip = false,
                        ambientColor = if (isDark) Color.Black.copy(alpha = 0.50f) else scheme.primary.copy(alpha = 0.22f),
                        spotColor = if (isDark) Color.Black.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.16f)
                    )
                    .clip(pillShape)
                    .onGloballyPositioned { coords ->
                        originInRoot = coords.positionInRoot()
                        sizePx = coords.size
                    }
                    .border(
                        width = if (isLiquid) 1.2.dp else 1.dp,
                        brush = rimBrush,
                        shape = pillShape
                    )
                    .clickable(role = Role.Button, onClick = onClick),
                contentAlignment = Alignment.Center
            ) {
                GlassOpticalBackdropLayer(
                    backdropState = ambientBackdrop,
                    style = activeStyle,
                    config = glassConfig,
                    cornerRadiusDp = pillCornerDp,
                    elementOriginInRoot = originInRoot,
                    elementSizePx = sizePx,
                    isDark = isDark,
                    trueBlack = trueBlack,
                    powerSave = powerSave,
                    accented = true,
                    isFloatingNav = true,
                    modifier = Modifier.matchParentSize()
                )
                Row(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewJournalEntryDialog(
    initialDateKey: String,
    todayKey: String,
    isAiEnabled: Boolean,
    onSelectStyle: (dateKey: String, style: JournalStyle) -> Unit,
    onOpenAiSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    var chosenDateKey by remember(initialDateKey) { mutableStateOf(initialDateKey) }
    var showDatePicker by remember { mutableStateOf(false) }
    val (modalColor, dialogBorder, cornerRadius, tonalElevation) = rememberJournalDialogChrome()
    val scrollState = rememberScrollState()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(cornerRadius),
            color = modalColor,
            tonalElevation = tonalElevation,
            border = dialogBorder,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .testTag("new_journal_entry_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "New Journal Entry",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Date picker row
                    com.example.ui.theme.SonderStyledSubCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showDatePicker = true }
                            .testTag("new_entry_date_picker_row")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Entry Date",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatFriendlyDateKey(chosenDateKey, todayKey),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "Change",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Text(
                        text = "Choose a journaling style",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    JournalStyle.entries.forEach { style ->
                        val enabled = !style.requiresAi || isAiEnabled
                        val icon = when (style) {
                            JournalStyle.CONVERSATIONAL -> Icons.Outlined.ChatBubbleOutline
                            JournalStyle.OPEN_ENDED -> Icons.Outlined.EditNote
                            JournalStyle.PROMPT_BASED -> Icons.Outlined.ListAlt
                        }
                        com.example.ui.theme.SonderStyledSubCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (enabled) 1f else 0.55f)
                                .clickable(enabled = enabled) {
                                    onSelectStyle(chosenDateKey, style)
                                }
                                .testTag("new_entry_style_${style.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = style.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (!enabled) {
                                            "Requires AI · Re-enable AI in Settings to use Conversational journaling"
                                        } else {
                                            style.subtitle
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    if (!isAiEnabled) {
                        TextButton(
                            onClick = onOpenAiSettings,
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Open AI Settings")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = runCatching {
            LocalDate.parse(chosenDateKey).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }.getOrElse {
            LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        val pickerColors = DatePickerDefaults.colors(containerColor = modalColor)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            shape = RoundedCornerShape(cornerRadius),
            colors = pickerColors,
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            chosenDateKey = picked.format(DateTimeFormatter.ISO_LOCAL_DATE)
                        }
                        showDatePicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState, colors = pickerColors)
        }
    }
}

@Composable
private fun JournalStylePill(style: JournalStyle) {
    val (bg, fg) = when (style) {
        JournalStyle.CONVERSATIONAL ->
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f) to MaterialTheme.colorScheme.onPrimaryContainer
        JournalStyle.OPEN_ENDED ->
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f) to MaterialTheme.colorScheme.onSecondaryContainer
        JournalStyle.PROMPT_BASED ->
            MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg
    ) {
        Text(
            text = style.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

private fun buildEntryPreview(
    entry: JournalEntry,
    messages: List<com.example.data.model.JournalChatMessage>
): String {
    val raw = when (entry.style) {
        JournalStyle.OPEN_ENDED -> entry.bodyText.trim()
        JournalStyle.PROMPT_BASED -> {
            val answered = entry.promptResponses.firstOrNull { it.answerText.isNotBlank() }
            when {
                answered != null -> "${answered.promptText} — ${answered.answerText}"
                entry.promptResponses.isNotEmpty() -> "${entry.promptResponses.size} prompt${if (entry.promptResponses.size == 1) "" else "s"} selected"
                else -> ""
            }
        }
        JournalStyle.CONVERSATIONAL -> {
            messages.lastOrNull { it.role == "user" }?.text
                ?: messages.lastOrNull()?.text
                ?: ""
        }
    }
    return if (raw.isBlank()) "" else MarkdownParser.plainTextPreview(raw)
}

internal fun formatFriendlyDateKey(dateKey: String, todayKey: String): String {
    if (dateKey == todayKey) return "Today"
    val yesterdayKey = runCatching {
        LocalDate.parse(todayKey).minusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE)
    }.getOrNull()
    if (dateKey == yesterdayKey) return "Yesterday"
    return runCatching {
        val fmt = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.getDefault())
        LocalDate.parse(dateKey).format(fmt)
    }.getOrDefault(dateKey)
}

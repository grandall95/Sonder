package com.example.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.ai.NanoAvailability
import com.example.data.model.AiEngineMode
import com.example.data.model.AiModelLabelFormatter
import com.example.data.model.AppLockMethod
import com.example.data.model.AppThemeMode
import com.example.data.model.AppUiStyle
import com.example.data.model.AssessmentType
import com.example.data.model.AutoExportSettings
import com.example.data.model.ColorPaletteTheme
import com.example.data.model.ExportContentType
import com.example.data.model.ExportDateFilter
import com.example.data.model.ExportFormat
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.outlined.Person
import com.example.data.model.ExportPresetRange
import com.example.data.model.GlassStyleConfig
import com.example.data.model.HolidayThemeId
import com.example.data.model.NotificationScheduleConfig
import com.example.data.model.NotificationSoundSelection
import com.example.data.model.PersonalizationFormatter
import com.example.data.model.ReminderCategory
import com.example.data.model.ScreeningReminderFrequency
import com.example.data.model.ScreeningReminderSchedule
import com.example.data.model.TemperatureReminderItem
import com.example.data.reminder.NotificationPermissionStatus
import com.example.ui.SonderUiState
import com.example.ui.components.PinSetupDialog
import com.example.ui.components.PinVerifyDialog
import kotlinx.coroutines.launch
import com.example.ui.components.ReleaseNotesDialog
import com.example.ui.theme.AmoledDisplayHelper
import com.example.ui.theme.HolidayThemeResolver
import com.example.ui.theme.LocalAppUiStyle
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalUiStyleMetrics
import com.example.ui.theme.SonderGlassBackdropHost
import com.example.ui.theme.SonderGlassPreviewCard
import com.example.ui.theme.SonderStyledCard
import com.example.ui.theme.SonderStyledSubCard
import java.time.Instant
import java.time.LocalDate
import java.time.Year
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsDetailScaffold(
    title: String,
    subtitle: String? = null,
    listState: LazyListState = rememberLazyListState(),
    enableBackHandler: Boolean = true,
    onBack: () -> Unit,
    content: LazyListScope.() -> Unit
) {
    val overlayHandlesBack = com.example.ui.components.LocalOverlayHandlesBack.current
    if (enableBackHandler && !overlayHandlesBack) {
        BackHandler(onBack = onBack)
    }
    val uiStyle = LocalAppUiStyle.current
    val metrics = LocalUiStyleMetrics.current

    SonderGlassBackdropHost(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = if (uiStyle.isGlassStyle) Color.Transparent else MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
            topBar = {
                TopAppBar(
                    title = {
                        Column(
                            modifier = Modifier.padding(
                                top = if (metrics.useGenerousHeader) 6.dp else 0.dp,
                                bottom = if (metrics.useGenerousHeader) 4.dp else 0.dp
                            )
                        ) {
                            Text(
                                text = title,
                                style = if (metrics.useGenerousHeader) {
                                    MaterialTheme.typography.headlineSmall
                                } else {
                                    MaterialTheme.typography.titleLarge
                                },
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            if (!subtitle.isNullOrBlank()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("settings_detail_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Settings"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = if (uiStyle.isGlassStyle) Color.Transparent else MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                        navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                        actionIconContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            }
        ) { innerPadding ->
            val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
                    .windowInsetsPadding(WindowInsets.ime.exclude(WindowInsets.navigationBars)),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = if (metrics.useGenerousHeader) 18.dp else 14.dp,
                        bottom = navBottom + if (metrics.useGenerousHeader) 18.dp else 14.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
                ) {
                    content()
                    item(key = "settings_version_footer") {
                        SettingsVersionFooter()
                    }
                }
            }
        }
    }
}

@Composable
internal fun SettingsVersionFooter(
    modifier: Modifier = Modifier
) {
    val currentYear = remember { Year.now().value }
    var showReleaseNotes by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.Transparent,
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .heightIn(min = 48.dp)
                .clickable(onClickLabel = "View release notes") {
                    showReleaseNotes = true
                }
                .testTag("settings_version_copyright_footer")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(
                        R.string.settings_version_copyright_footer,
                        BuildConfig.VERSION_NAME,
                        BuildConfig.VERSION_CODE,
                        currentYear
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Tap to view release notes",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    if (showReleaseNotes) {
        ReleaseNotesDialog(onDismiss = { showReleaseNotes = false })
    }
}

@Composable
internal fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val metrics = LocalUiStyleMetrics.current
    SonderStyledCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(metrics.cardPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleLarge)
            content()
        }
    }
}

// 1a. Personalization Sub-Screen (Your Name, AI Sharing Toggle, AI Companion Name)
@Composable
fun PersonalizationSettingsScreen(
    state: SonderUiState,
    onSaveUserName: (String) -> Unit,
    onToggleShareNameWithAi: (Boolean) -> Unit,
    onSaveAiAssistantName: (String) -> Unit,
    onBack: () -> Unit
) {
    val prefs = state.preferences
    val aiEnabled = prefs.isAiEnabled
    var userNameDraft by remember(prefs.resolvedUserName) { mutableStateOf(prefs.resolvedUserName) }
    var aiNameDraft by remember(prefs.resolvedAiName) { mutableStateOf(prefs.resolvedAiName) }

    val cleanUserDraft = PersonalizationFormatter.sanitizeUserName(userNameDraft)
    val hasUserNameChange = cleanUserDraft != prefs.resolvedUserName
    val canClearUserName = prefs.hasUserName || userNameDraft.isNotEmpty()

    val previewAiName = AiModelLabelFormatter.sanitizeAiName(aiNameDraft)
    val hasAiNameChange = previewAiName != prefs.resolvedAiName
    val canResetAiName = prefs.resolvedAiName != AiModelLabelFormatter.DEFAULT_AI_NAME ||
        aiNameDraft.trim() != AiModelLabelFormatter.DEFAULT_AI_NAME

    SettingsDetailScaffold(
        title = "Personalization",
        subtitle = if (prefs.hasUserName) {
            "Personalized for ${prefs.resolvedUserName}"
        } else {
            "Optional name for app greetings, AI & exports"
        },
        onBack = onBack
    ) {
        item(key = "personalization_user_name") {
            SettingsSectionCard(title = "Your Name (Optional)") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Optionally share your name to personalize the Today greeting, Insights subtitle, exported reports, and AI conversations. Leaving this blank changes nothing about how Sonder looks or behaves.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = userNameDraft,
                        onValueChange = { updated ->
                            if (updated.length <= PersonalizationFormatter.MAX_USER_NAME_LENGTH) {
                                userNameDraft = updated
                            }
                        },
                        singleLine = true,
                        label = { Text("Your Name") },
                        placeholder = { Text("Leave blank to stay anonymous") },
                        supportingText = {
                            Text(
                                text = if (cleanUserDraft.isNotBlank()) {
                                    "Preview: Good morning, $cleanUserDraft."
                                } else {
                                    "Preview: Good morning."
                                }
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("personalization_user_name_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { onSaveUserName(userNameDraft) },
                            enabled = hasUserNameChange,
                            modifier = Modifier.testTag("save_user_name_button")
                        ) {
                            Text("Save Name")
                        }
                        if (canClearUserName) {
                            TextButton(
                                onClick = {
                                    userNameDraft = ""
                                    if (prefs.hasUserName) {
                                        onSaveUserName("")
                                    }
                                },
                                modifier = Modifier.testTag("clear_user_name_button")
                            ) {
                                Text("Clear")
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (prefs.hasUserName) 1f else 0.55f),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Share my name with AI",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (prefs.aiEngineMode == AiEngineMode.CUSTOM_BYOK) {
                                    "Lets AI address you naturally in chats, takeaways, and trends. Note: With an online BYOK model, your name is included in prompts sent to that provider."
                                } else {
                                    "Lets AI address you naturally in conversations, daily takeaways, and trend insights."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = prefs.shareNameWithAi,
                            onCheckedChange = onToggleShareNameWithAi,
                            modifier = Modifier.testTag("share_name_with_ai_switch")
                        )
                    }
                }
            }
        }

        item(key = "personalization_ai_companion_name") {
            SettingsSectionCard(title = "AI Companion Name") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (aiEnabled) 1f else 0.48f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (aiEnabled) {
                            "Personalize the name used for AI conversations, persona prompts, and journal exports. Leave blank to use ${AiModelLabelFormatter.DEFAULT_AI_NAME}."
                        } else {
                            "Enable AI Features to customize your companion's name."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = aiNameDraft,
                        onValueChange = { updated ->
                            if (updated.length <= AiModelLabelFormatter.MAX_AI_NAME_LENGTH) {
                                aiNameDraft = updated
                            }
                        },
                        enabled = aiEnabled,
                        singleLine = true,
                        label = { Text("Companion Name") },
                        placeholder = { Text(AiModelLabelFormatter.DEFAULT_AI_NAME) },
                        supportingText = {
                            Text(
                                text = "Shown in conversations as: $previewAiName (${state.activeSimpleModelLabel})"
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_assistant_name_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { onSaveAiAssistantName(aiNameDraft) },
                            enabled = aiEnabled && hasAiNameChange,
                            modifier = Modifier.testTag("save_ai_name_button")
                        ) {
                            Text("Save Name")
                        }
                        if (canResetAiName) {
                            TextButton(
                                onClick = {
                                    aiNameDraft = AiModelLabelFormatter.DEFAULT_AI_NAME
                                    if (prefs.resolvedAiName != AiModelLabelFormatter.DEFAULT_AI_NAME) {
                                        onSaveAiAssistantName(AiModelLabelFormatter.DEFAULT_AI_NAME)
                                    }
                                },
                                enabled = aiEnabled,
                                modifier = Modifier.testTag("reset_ai_name_button")
                            ) {
                                Text("Reset to ${AiModelLabelFormatter.DEFAULT_AI_NAME}")
                            }
                        }
                    }
                }
            }
        }
    }
}

// 1. AI Reflection Engine Sub-Screen
@Composable
fun AiEngineSettingsScreen(
    state: SonderUiState,
    onToggleAiEnabled: (Boolean) -> Unit,
    onToggleAiEmojis: (Boolean) -> Unit,
    onOpenPersonalization: () -> Unit,
    onSelectAiMode: (AiEngineMode) -> Unit,
    onOpenCustomAiSubmenu: () -> Unit,
    onDownloadNano: () -> Unit,
    onRefreshNano: () -> Unit,
    onBack: () -> Unit
) {
    val prefs = state.preferences
    val aiEnabled = prefs.isAiEnabled

    SettingsDetailScaffold(
        title = "AI Reflection Engine",
        subtitle = state.activeConversationSpeakerLabel,
        onBack = onBack
    ) {
        item {
            SettingsSectionCard(title = "AI Features") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (aiEnabled) Icons.Outlined.AutoAwesome else Icons.Outlined.Block,
                            contentDescription = null,
                            tint = if (aiEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Enable AI Features",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (aiEnabled) {
                                    "On — powers Conversational journaling, daily takeaways, and AI trend analysis."
                                } else {
                                    "Off — AI features are disabled. Open-Ended and Prompt-Based journaling, check-ins, charts, and screenings remain fully active."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = aiEnabled,
                        onCheckedChange = onToggleAiEnabled,
                        modifier = Modifier.testTag("ai_master_enabled_switch")
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (aiEnabled) 1f else 0.48f),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Mood,
                            contentDescription = null,
                            tint = if (aiEnabled && prefs.aiEmojiRepliesEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Allow Emojis in AI Replies",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "You can always send emojis. When on, the AI may include 0–2 fitting emojis lightly (never during distress or crisis moments).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = prefs.aiEmojiRepliesEnabled,
                        enabled = aiEnabled,
                        onCheckedChange = onToggleAiEmojis,
                        modifier = Modifier.testTag("ai_emoji_replies_switch")
                    )
                }
            }
        }

        item {
            SettingsSectionCard(title = "AI Companion Name") {
                SonderStyledSubCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenPersonalization)
                        .testTag("open_personalization_from_ai_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Edit in Personalization",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (prefs.hasUserName) {
                                    "Your name: ${prefs.resolvedUserName} · Companion: ${prefs.resolvedAiName}"
                                } else {
                                    "Companion: ${prefs.resolvedAiName} · Optional user name"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Open Personalization settings",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            SettingsSectionCard(title = "Choose Reflection Engine") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (aiEnabled) 1f else 0.48f)
                ) {
                    AiEngineMode.selectableEngines.forEach { mode ->
                        val isSelected = if (aiEnabled) {
                            prefs.aiEngineMode == mode
                        } else {
                            prefs.lastActiveAiEngineMode == mode
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = aiEnabled) { onSelectAiMode(mode) }
                                .padding(vertical = 4.dp)
                                .testTag("ai_mode_${mode.name.lowercase()}"),
                            verticalAlignment = Alignment.Top
                        ) {
                            RadioButton(
                                selected = isSelected,
                                enabled = aiEnabled,
                                onClick = { onSelectAiMode(mode) }
                            )
                            Column(modifier = Modifier.padding(top = 8.dp)) {
                                Text(mode.label, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = mode.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            SettingsSectionCard(title = "Bring Your Own Key (BYOK)") {
                SonderStyledSubCard(
                    accented = aiEnabled && prefs.aiEngineMode == AiEngineMode.CUSTOM_BYOK,
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (aiEnabled) 1f else 0.48f)
                        .clickable(enabled = aiEnabled, onClick = onOpenCustomAiSubmenu)
                        .testTag("open_custom_ai_submenu_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = null,
                            tint = if (aiEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Configure Custom AI Models & API Keys",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${state.activeCustomBadgeText} · Gemini, OpenAI, Grok, Groq, OpenRouter & Compatible",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Open Custom AI Model setup",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (aiEnabled) 1f else 0.48f)
                        .padding(top = 4.dp)
                        .testTag("byok_engine_privacy_reminder"),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .size(16.dp)
                            .padding(top = 2.dp)
                    )
                    Text(
                        text = "Online BYOK models follow each provider's terms & privacy policy and MAY use shared data for training. For better privacy, consider on-board Gemini Nano.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            SettingsSectionCard(title = "On-Device Gemini Nano") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (aiEnabled) 1f else 0.48f),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("AICore Device Status", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = when {
                                !aiEnabled -> "AI features are currently disabled."
                                else -> when (val nano = state.nanoAvailability) {
                                    NanoAvailability.Checking -> "Checking AICore availability…"
                                    NanoAvailability.Available -> "Ready for offline journaling on this device."
                                    NanoAvailability.Downloadable -> "Supported! Tap Download to install locally."
                                    is NanoAvailability.Downloading -> "Downloading model (${nano.bytesDownloaded / 1024 / 1024} MB)…"
                                    is NanoAvailability.Unavailable -> nano.reason
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    when (state.nanoAvailability) {
                        NanoAvailability.Downloadable -> {
                            FilledTonalButton(onClick = onDownloadNano, enabled = aiEnabled) {
                                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Download")
                            }
                        }
                        is NanoAvailability.Downloading -> {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        }
                        else -> {
                            TextButton(onClick = onRefreshNano, enabled = aiEnabled) {
                                Text("Recheck")
                            }
                        }
                    }
                }
            }
        }
    }
}

private enum class PdfPassphraseDialogIntent {
    NONE,
    SET_SAVED_PDF_PASSPHRASE,
    ON_DEMAND_NEW_OR_ONE_TIME,
    ON_DEMAND_UPDATE_SAVED
}

private enum class OnDemandExportAction {
    SAVE_TO_DEVICE,
    SHARE
}

// 2. Export Reports Sub-Screen (On-Demand + Independent Automated Exports + Optional AES-256 PDF Protection)
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExportReportsSettingsScreen(
    state: SonderUiState,
    onExportToDevice: (
        filter: ExportDateFilter,
        contentType: ExportContentType,
        format: ExportFormat,
        passwordProtectPdf: Boolean,
        pdfPassphrase: String?,
        saveAsDefaultPdfPassphrase: Boolean
    ) -> Unit,
    onShareExport: (
        filter: ExportDateFilter,
        contentType: ExportContentType,
        format: ExportFormat,
        passwordProtectPdf: Boolean,
        pdfPassphrase: String?,
        saveAsDefaultPdfPassphrase: Boolean
    ) -> Unit,
    onGetSavedPdfPassphrase: suspend () -> String,
    onVerifySavedPdfPassphrase: suspend (String) -> Boolean,
    onSaveDefaultPdfPassphrase: (String) -> Unit,
    onCopyBackupPassphraseToPdf: () -> Unit,
    onClearDefaultPdfPassphrase: () -> Unit,
    onUpdateAutoExportSettings: (ExportContentType, AutoExportSettings) -> Unit,
    onPickAutoExportFolder: (ExportContentType) -> Unit,
    onUseSameAutoExportFolder: (ExportContentType, uriString: String, displayName: String) -> Unit,
    onRunAutoExportNow: (ExportContentType) -> Unit,
    onVerifyPin: suspend (String) -> Boolean,
    onRequestDeviceSecurityAuth: (title: String, subtitle: String, onSuccess: () -> Unit) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val prefs = state.preferences
    val capability = state.deviceAuthCapability

    var exportContentType by remember { mutableStateOf(ExportContentType.JOURNAL_AND_MOODS) }
    var exportFormat by remember { mutableStateOf(ExportFormat.PDF) }
    var passwordProtectOnDemand by remember { mutableStateOf(false) }
    var exportFilter by remember {
        mutableStateOf<ExportDateFilter>(ExportDateFilter.Preset(ExportPresetRange.LAST_14_DAYS))
    }
    var showSingleDatePicker by remember { mutableStateOf(false) }
    var showCustomRangePicker by remember { mutableStateOf(false) }

    var pendingExportAction by remember { mutableStateOf<OnDemandExportAction?>(null) }
    var showPdfChoiceDialog by remember { mutableStateOf(false) }
    var pdfPassphraseDialogIntent by remember { mutableStateOf(PdfPassphraseDialogIntent.NONE) }
    var showClearPdfPassphraseConfirm by remember { mutableStateOf(false) }
    var pendingPinVerificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pendingPassphraseVerificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun verifyIdentityThen(reasonSubtitle: String, onVerified: () -> Unit) {
        when {
            capability.isAvailable -> {
                onRequestDeviceSecurityAuth(
                    "Verify Your Identity",
                    reasonSubtitle,
                    onVerified
                )
            }
            prefs.hasAppPinConfigured -> {
                pendingPinVerificationAction = onVerified
            }
            prefs.hasSavedPdfPassphrase -> {
                pendingPassphraseVerificationAction = onVerified
            }
            else -> onVerified()
        }
    }

    fun dispatchOnDemandExport(
        action: OnDemandExportAction,
        protectPdf: Boolean,
        passphrase: String?,
        saveAsDefault: Boolean
    ) {
        when (action) {
            OnDemandExportAction.SAVE_TO_DEVICE -> onExportToDevice(
                exportFilter,
                exportContentType,
                exportFormat,
                protectPdf,
                passphrase,
                saveAsDefault
            )
            OnDemandExportAction.SHARE -> onShareExport(
                exportFilter,
                exportContentType,
                exportFormat,
                protectPdf,
                passphrase,
                saveAsDefault
            )
        }
    }

    fun initiateOnDemandExport(action: OnDemandExportAction) {
        val protectActive = exportFormat == ExportFormat.PDF && passwordProtectOnDemand
        if (!protectActive) {
            dispatchOnDemandExport(action, protectPdf = false, passphrase = null, saveAsDefault = false)
            return
        }
        pendingExportAction = action
        if (prefs.hasSavedPdfPassphrase) {
            showPdfChoiceDialog = true
        } else {
            pdfPassphraseDialogIntent = PdfPassphraseDialogIntent.ON_DEMAND_NEW_OR_ONE_TIME
        }
    }

    val earliestDate = remember(
        exportContentType,
        state.allCheckIns,
        state.allDailyEntries,
        state.allJournalEntries,
        state.allAssessments
    ) {
        val zone = ZoneId.systemDefault()
        when (exportContentType) {
            ExportContentType.JOURNAL_AND_MOODS -> {
                (state.allCheckIns.map { it.dateKey } +
                    state.allDailyEntries.map { it.dateKey } +
                    state.allJournalEntries.map { it.dateKey })
                    .mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
                    .minOrNull()
            }
            ExportContentType.SCREENINGS_ONLY -> {
                state.allAssessments.minOfOrNull { it.completedAtMillis }?.let {
                    Instant.ofEpochMilli(it).atZone(zone).toLocalDate()
                }
            }
        }
    }

    val resolvedExportWindow = remember(exportFilter, earliestDate) {
        exportFilter.resolve(earliestAvailableDate = earliestDate)
    }

    val isProtectedPreview = exportFormat == ExportFormat.PDF && passwordProtectOnDemand
    val previewFileName = remember(resolvedExportWindow, exportContentType, exportFormat, isProtectedPreview) {
        val base = resolvedExportWindow.buildFileName(exportContentType, exportFormat)
        if (isProtectedPreview && base.endsWith(".pdf", ignoreCase = true)) {
            base.dropLast(4) + "_Protected.pdf"
        } else {
            base
        }
    }

    val matchingExportSummary = remember(
        resolvedExportWindow,
        exportContentType,
        state.allCheckIns,
        state.allDailyEntries,
        state.allJournalEntries,
        state.allAssessments
    ) {
        when (exportContentType) {
            ExportContentType.JOURNAL_AND_MOODS -> {
                val checks = state.allCheckIns.count {
                    it.dateKey >= resolvedExportWindow.startKey && it.dateKey <= resolvedExportWindow.endKey
                }
                val entries = state.allJournalEntries.count {
                    it.dateKey >= resolvedExportWindow.startKey && it.dateKey <= resolvedExportWindow.endKey
                }
                val days = state.allDailyEntries.count {
                    it.dateKey >= resolvedExportWindow.startKey && it.dateKey <= resolvedExportWindow.endKey
                }
                "$checks temp check${if (checks == 1) "" else "s"} · $entries journal entr${if (entries == 1) "y" else "ies"} · $days daily log${if (days == 1) "" else "s"}"
            }
            ExportContentType.SCREENINGS_ONLY -> {
                val matching = state.allAssessments.filter {
                    it.completedAtMillis in resolvedExportWindow.startMillis..resolvedExportWindow.endMillis
                }
                val phqCount = matching.count { it.type == AssessmentType.PHQ9 }
                val gadCount = matching.count { it.type == AssessmentType.GAD7 }
                "$phqCount PHQ-9 · $gadCount GAD-7 screening${if (matching.size == 1) "" else "s"}"
            }
        }
    }

    SettingsDetailScaffold(
        title = "Export Reports",
        subtitle = "On-demand & independent automated reports",
        onBack = onBack
    ) {
        // 1. On-Demand Report Export Card
        item {
            SettingsSectionCard(title = "On-Demand Export") {
                Text("Report Type", style = MaterialTheme.typography.labelLarge)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ExportContentType.entries.forEachIndexed { idx, contentType ->
                        SegmentedButton(
                            selected = exportContentType == contentType,
                            onClick = { exportContentType = contentType },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = idx,
                                count = ExportContentType.entries.size
                            ),
                            label = { Text(contentType.label) },
                            modifier = Modifier.testTag("export_content_${contentType.name.lowercase()}")
                        )
                    }
                }

                Text(
                    text = when (exportContentType) {
                        ExportContentType.JOURNAL_AND_MOODS ->
                            "Exports your temperature checks, end-of-day moods, feelings, factors, and journal reflections (excludes PHQ-9/GAD-7 screenings)."
                        ExportContentType.SCREENINGS_ONLY ->
                            "Exports a PHQ-9 & GAD-7 screening report showing each test's exact 14-day prior reflection period, scores, severity band, and item responses."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text("Format", style = MaterialTheme.typography.labelLarge)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ExportFormat.entries.forEachIndexed { idx, fmt ->
                        SegmentedButton(
                            selected = exportFormat == fmt,
                            onClick = { exportFormat = fmt },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = idx,
                                count = ExportFormat.entries.size
                            ),
                            label = { Text(if (fmt == ExportFormat.PDF) "PDF (Default)" else "Markdown") },
                            modifier = Modifier.testTag("export_format_${fmt.name.lowercase()}")
                        )
                    }
                }

                AnimatedVisibility(visible = exportFormat == ExportFormat.PDF) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { passwordProtectOnDemand = !passwordProtectOnDemand }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Password-Protect PDF",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            Text(
                                text = if (prefs.hasSavedPdfPassphrase) {
                                    "Encrypts with AES-256. Use your saved PDF passphrase or enter a one-time passphrase."
                                } else {
                                    "Encrypts with AES-256 using a passphrase you enter when exporting (no saved passphrase required)."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = passwordProtectOnDemand,
                            onCheckedChange = { passwordProtectOnDemand = it },
                            modifier = Modifier.testTag("export_on_demand_password_protect_switch")
                        )
                    }
                }

                Text("Date Selection", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExportPresetRange.entries.forEach { preset ->
                        val selected = (exportFilter as? ExportDateFilter.Preset)?.preset == preset
                        FilterChip(
                            selected = selected,
                            onClick = { exportFilter = ExportDateFilter.Preset(preset) },
                            label = { Text(preset.label) },
                            modifier = Modifier.testTag("export_preset_${preset.name.lowercase()}")
                        )
                    }
                    FilterChip(
                        selected = exportFilter is ExportDateFilter.SingleDate,
                        onClick = { showSingleDatePicker = true },
                        leadingIcon = {
                            Icon(
                                Icons.Outlined.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Specific Date") },
                        modifier = Modifier.testTag("export_filter_single_date")
                    )
                    FilterChip(
                        selected = exportFilter is ExportDateFilter.CustomRange,
                        onClick = { showCustomRangePicker = true },
                        leadingIcon = {
                            Icon(
                                Icons.Outlined.DateRange,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Custom Range") },
                        modifier = Modifier.testTag("export_filter_custom_range")
                    )
                }

                SonderStyledSubCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = resolvedExportWindow.displayLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (exportFilter is ExportDateFilter.SingleDate || exportFilter is ExportDateFilter.CustomRange) {
                                TextButton(
                                    onClick = {
                                        if (exportFilter is ExportDateFilter.SingleDate) {
                                            showSingleDatePicker = true
                                        } else {
                                            showCustomRangePicker = true
                                        }
                                    }
                                ) {
                                    Text("Change")
                                }
                            }
                        }
                        Text(
                            text = matchingExportSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "File: $previewFileName",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { initiateOnDemandExport(OnDemandExportAction.SAVE_TO_DEVICE) },
                        enabled = !state.isExporting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("export_save_device_button")
                    ) {
                        Icon(
                            imageVector = if (isProtectedPreview) Icons.Outlined.Lock else Icons.Outlined.Description,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (isProtectedPreview) {
                                "Save Protected PDF"
                            } else {
                                "Save to Device (${exportFormat.extension.uppercase()})"
                            }
                        )
                    }

                    OutlinedButton(
                        onClick = { initiateOnDemandExport(OnDemandExportAction.SHARE) },
                        enabled = !state.isExporting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("export_share_button")
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isProtectedPreview) "Share Protected PDF" else "Share Report")
                    }
                }
            }
        }

        // 2. Dedicated Saved PDF Passphrase Card
        item {
            SavedPdfPassphraseCard(
                hasSavedPdfPassphrase = prefs.hasSavedPdfPassphrase,
                hasSavedBackupPassphrase = prefs.hasSavedBackupPassphrase,
                onSetOrUpdatePassphrase = {
                    if (prefs.hasSavedPdfPassphrase) {
                        verifyIdentityThen("Verify your identity before changing your saved PDF passphrase.") {
                            pdfPassphraseDialogIntent = PdfPassphraseDialogIntent.SET_SAVED_PDF_PASSPHRASE
                        }
                    } else {
                        pdfPassphraseDialogIntent = PdfPassphraseDialogIntent.SET_SAVED_PDF_PASSPHRASE
                    }
                },
                onMatchBackupPassphrase = {
                    if (prefs.hasSavedPdfPassphrase) {
                        verifyIdentityThen("Verify your identity before updating your saved PDF passphrase.") {
                            onCopyBackupPassphraseToPdf()
                        }
                    } else {
                        onCopyBackupPassphraseToPdf()
                    }
                },
                onRemovePassphrase = {
                    verifyIdentityThen("Verify your identity before removing your saved PDF passphrase.") {
                        showClearPdfPassphraseConfirm = true
                    }
                }
            )
        }

        // 3. Independent Automated Export: Journal & Moods
        item {
            AutoExportSectionCard(
                contentType = ExportContentType.JOURNAL_AND_MOODS,
                settings = prefs.journalAutoExportSettings,
                hasSavedPdfPassphrase = prefs.hasSavedPdfPassphrase,
                otherFolderUriString = prefs.screeningsAutoExportSettings.folderUriString,
                otherFolderDisplayName = prefs.screeningsAutoExportSettings.folderDisplayName,
                isBusy = state.isJournalAutoExporting,
                onUpdateSettings = { updated ->
                    onUpdateAutoExportSettings(ExportContentType.JOURNAL_AND_MOODS, updated)
                },
                onPickFolder = { onPickAutoExportFolder(ExportContentType.JOURNAL_AND_MOODS) },
                onUseSameFolderAsOther = { uriStr, label ->
                    onUseSameAutoExportFolder(ExportContentType.JOURNAL_AND_MOODS, uriStr, label)
                },
                onSetPdfPassphraseShortcut = {
                    if (prefs.hasSavedPdfPassphrase) {
                        verifyIdentityThen("Verify your identity before changing your saved PDF passphrase.") {
                            pdfPassphraseDialogIntent = PdfPassphraseDialogIntent.SET_SAVED_PDF_PASSPHRASE
                        }
                    } else {
                        pdfPassphraseDialogIntent = PdfPassphraseDialogIntent.SET_SAVED_PDF_PASSPHRASE
                    }
                },
                onRequestNotificationPermission = onRequestNotificationPermission,
                onRunExportNow = { onRunAutoExportNow(ExportContentType.JOURNAL_AND_MOODS) },
                onShowMessage = onShowMessage
            )
        }

        // 4. Independent Automated Export: PHQ-9 & GAD-7
        item {
            AutoExportSectionCard(
                contentType = ExportContentType.SCREENINGS_ONLY,
                settings = prefs.screeningsAutoExportSettings,
                hasSavedPdfPassphrase = prefs.hasSavedPdfPassphrase,
                otherFolderUriString = prefs.journalAutoExportSettings.folderUriString,
                otherFolderDisplayName = prefs.journalAutoExportSettings.folderDisplayName,
                isBusy = state.isScreeningsAutoExporting,
                onUpdateSettings = { updated ->
                    onUpdateAutoExportSettings(ExportContentType.SCREENINGS_ONLY, updated)
                },
                onPickFolder = { onPickAutoExportFolder(ExportContentType.SCREENINGS_ONLY) },
                onUseSameFolderAsOther = { uriStr, label ->
                    onUseSameAutoExportFolder(ExportContentType.SCREENINGS_ONLY, uriStr, label)
                },
                onSetPdfPassphraseShortcut = {
                    if (prefs.hasSavedPdfPassphrase) {
                        verifyIdentityThen("Verify your identity before changing your saved PDF passphrase.") {
                            pdfPassphraseDialogIntent = PdfPassphraseDialogIntent.SET_SAVED_PDF_PASSPHRASE
                        }
                    } else {
                        pdfPassphraseDialogIntent = PdfPassphraseDialogIntent.SET_SAVED_PDF_PASSPHRASE
                    }
                },
                onRequestNotificationPermission = onRequestNotificationPermission,
                onRunExportNow = { onRunAutoExportNow(ExportContentType.SCREENINGS_ONLY) },
                onShowMessage = onShowMessage
            )
        }
    }

    if (showPdfChoiceDialog) {
        PdfPassphraseChoiceDialog(
            onUseSaved = {
                val action = pendingExportAction
                showPdfChoiceDialog = false
                pendingExportAction = null
                if (action != null) {
                    scope.launch {
                        val saved = onGetSavedPdfPassphrase()
                        if (saved.length >= 8) {
                            dispatchOnDemandExport(action, protectPdf = true, passphrase = saved, saveAsDefault = false)
                        } else {
                            onShowMessage("Saved PDF passphrase could not be read. Please enter a new passphrase.")
                            pendingExportAction = action
                            pdfPassphraseDialogIntent = PdfPassphraseDialogIntent.ON_DEMAND_UPDATE_SAVED
                        }
                    }
                }
            },
            onUseOneTime = {
                showPdfChoiceDialog = false
                pdfPassphraseDialogIntent = PdfPassphraseDialogIntent.ON_DEMAND_NEW_OR_ONE_TIME
            },
            onUpdateSavedAndExport = {
                showPdfChoiceDialog = false
                verifyIdentityThen("Verify your identity before updating your saved PDF passphrase.") {
                    pdfPassphraseDialogIntent = PdfPassphraseDialogIntent.ON_DEMAND_UPDATE_SAVED
                }
            },
            onDismiss = {
                showPdfChoiceDialog = false
                pendingExportAction = null
            }
        )
    }

    when (pdfPassphraseDialogIntent) {
        PdfPassphraseDialogIntent.NONE -> Unit
        PdfPassphraseDialogIntent.SET_SAVED_PDF_PASSPHRASE -> {
            VaultPassphraseDialog(
                title = if (prefs.hasSavedPdfPassphrase) "Update PDF Passphrase" else "Set PDF Passphrase",
                subtitle = "Choose a passphrase (at least 8 characters) to store securely in Android Keystore for password-protected PDF reports.",
                confirmLabel = "Save Passphrase",
                requireConfirmation = true,
                onConfirm = { newPass ->
                    pdfPassphraseDialogIntent = PdfPassphraseDialogIntent.NONE
                    onSaveDefaultPdfPassphrase(newPass)
                },
                onDismiss = { pdfPassphraseDialogIntent = PdfPassphraseDialogIntent.NONE }
            )
        }
        PdfPassphraseDialogIntent.ON_DEMAND_NEW_OR_ONE_TIME -> {
            val isOneTimeOverride = prefs.hasSavedPdfPassphrase
            val action = pendingExportAction
            VaultPassphraseDialog(
                title = if (isOneTimeOverride) "One-Time PDF Passphrase" else "Password-Protect PDF",
                subtitle = if (isOneTimeOverride) {
                    "Enter a one-time passphrase (at least 8 characters) for this PDF only. Your saved PDF passphrase stays unchanged."
                } else {
                    "Set a passphrase (at least 8 characters) to encrypt this PDF with AES-256. Sonder cannot recover this passphrase if forgotten."
                },
                confirmLabel = "Protect & Export",
                requireConfirmation = true,
                showSaveAsDefaultOption = !isOneTimeOverride,
                initialSaveAsDefault = false,
                onConfirmWithOption = { passphrase, saveAsDefault ->
                    pdfPassphraseDialogIntent = PdfPassphraseDialogIntent.NONE
                    pendingExportAction = null
                    if (action != null) {
                        dispatchOnDemandExport(
                            action = action,
                            protectPdf = true,
                            passphrase = passphrase,
                            saveAsDefault = saveAsDefault
                        )
                    }
                },
                onDismiss = {
                    pdfPassphraseDialogIntent = PdfPassphraseDialogIntent.NONE
                    pendingExportAction = null
                }
            )
        }
        PdfPassphraseDialogIntent.ON_DEMAND_UPDATE_SAVED -> {
            val action = pendingExportAction
            VaultPassphraseDialog(
                title = "Update Saved PDF Passphrase & Export",
                subtitle = "Enter a new passphrase (at least 8 characters). This updates your saved PDF passphrase and protects this export.",
                confirmLabel = "Update & Export",
                requireConfirmation = true,
                onConfirm = { newPass ->
                    pdfPassphraseDialogIntent = PdfPassphraseDialogIntent.NONE
                    pendingExportAction = null
                    if (action != null) {
                        dispatchOnDemandExport(
                            action = action,
                            protectPdf = true,
                            passphrase = newPass,
                            saveAsDefault = true
                        )
                    }
                },
                onDismiss = {
                    pdfPassphraseDialogIntent = PdfPassphraseDialogIntent.NONE
                    pendingExportAction = null
                }
            )
        }
    }

    if (showClearPdfPassphraseConfirm) {
        val journalProtected = prefs.journalAutoExportSettings.enabled && prefs.journalAutoExportSettings.isPdfProtectionActive
        val screeningsProtected = prefs.screeningsAutoExportSettings.enabled && prefs.screeningsAutoExportSettings.isPdfProtectionActive
        val anyProtected = journalProtected || screeningsProtected
        AlertDialog(
            onDismissRequest = { showClearPdfPassphraseConfirm = false },
            title = { Text("Remove Saved PDF Passphrase?", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Text(
                    text = if (anyProtected) {
                        "Removing your saved PDF passphrase will pause password-protected automated PDF exports until you set a new passphrase or turn off PDF password protection."
                    } else {
                        "You can still enter a one-time passphrase anytime you export a password-protected PDF on demand."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearPdfPassphraseConfirm = false
                        onClearDefaultPdfPassphrase()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_clear_pdf_passphrase_button")
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearPdfPassphraseConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    pendingPinVerificationAction?.let { pendingAction ->
        PinVerifyDialog(
            title = "Verify Passcode",
            subtitle = "Enter your Sonder 4-digit passcode to modify your saved PDF passphrase.",
            onVerifyPin = onVerifyPin,
            onVerified = {
                pendingPinVerificationAction = null
                pendingAction()
            },
            onDismiss = { pendingPinVerificationAction = null }
        )
    }

    pendingPassphraseVerificationAction?.let { pendingAction ->
        VerifySavedPassphraseDialog(
            title = "Verify Current PDF Passphrase",
            subtitle = "Enter your current saved PDF passphrase before updating or removing it.",
            onVerifyPassphrase = onVerifySavedPdfPassphrase,
            onVerified = {
                pendingPassphraseVerificationAction = null
                pendingAction()
            },
            onDismiss = { pendingPassphraseVerificationAction = null }
        )
    }

    if (showSingleDatePicker) {
        val initialMillis = (exportFilter as? ExportDateFilter.SingleDate)
            ?.date
            ?.atStartOfDay(ZoneOffset.UTC)
            ?.toInstant()
            ?.toEpochMilli()
            ?: LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showSingleDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            exportFilter = ExportDateFilter.SingleDate(picked)
                        }
                        showSingleDatePicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showSingleDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showCustomRangePicker) {
        val existingRange = exportFilter as? ExportDateFilter.CustomRange
        val defaultEnd = existingRange?.endDate ?: LocalDate.now()
        val defaultStart = existingRange?.startDate ?: defaultEnd.minusDays(13)
        val rangeState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = defaultStart.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            initialSelectedEndDateMillis = defaultEnd.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showCustomRangePicker = false },
            confirmButton = {
                TextButton(
                    enabled = rangeState.selectedStartDateMillis != null,
                    onClick = {
                        val startMillis = rangeState.selectedStartDateMillis
                        val endMillis = rangeState.selectedEndDateMillis ?: startMillis
                        if (startMillis != null && endMillis != null) {
                            val startDate = Instant.ofEpochMilli(startMillis).atZone(ZoneOffset.UTC).toLocalDate()
                            val endDate = Instant.ofEpochMilli(endMillis).atZone(ZoneOffset.UTC).toLocalDate()
                            exportFilter = ExportDateFilter.CustomRange(startDate, endDate)
                        }
                        showCustomRangePicker = false
                    }
                ) { Text("Apply Range") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomRangePicker = false }) { Text("Cancel") }
            }
        ) {
            DateRangePicker(
                state = rangeState,
                modifier = Modifier.height(460.dp)
            )
        }
    }
}

// 3. Appearance & Color Themes Sub-Screen
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppearanceSettingsScreen(
    state: SonderUiState,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectUiStyle: (AppUiStyle) -> Unit = {},
    onUpdateGlassStyleConfig: (GlassStyleConfig) -> Unit = {},
    onResetGlassStyleConfig: () -> Unit = {},
    onSelectColorPalette: (ColorPaletteTheme) -> Unit,
    onToggleHolidayThemesAuto: (Boolean) -> Unit,
    onSelectHolidayThemeOverride: (HolidayThemeId?) -> Unit,
    onToggleAmoledTrueBlack: (Boolean) -> Unit,
    onToggleAmoledOverride: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val prefs = state.preferences
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val amoledSupport = remember(context) { AmoledDisplayHelper.detectAmoledSupport(context) }
    val amoledSwitchInteractive = amoledSupport.isLikelySupported || prefs.amoledOverrideEnabled
    val todayHoliday = remember { HolidayThemeResolver.activeHoliday(LocalDate.now()) }
    val effectiveHoliday = remember(prefs.holidayThemesAutoEnabled, prefs.holidayThemeOverride) {
        HolidayThemeResolver.resolveEffectiveHoliday(
            autoEnabled = prefs.holidayThemesAutoEnabled,
            override = prefs.holidayThemeOverride,
            today = LocalDate.now()
        )
    }

    val dynamicPrimaryColor = remember(supportsDynamic, isDark) {
        if (supportsDynamic) {
            if (isDark) dynamicDarkColorScheme(context).primary
            else dynamicLightColorScheme(context).primary
        } else null
    }

    SettingsDetailScaffold(
        title = "Appearance & Color Themes",
        subtitle = buildString {
            append(prefs.themeMode.label)
            if (isDark && prefs.amoledTrueBlackEnabled) append(" (True Black)")
            append(" · ")
            append(prefs.uiStyle.label)
            append(" · ")
            append(effectiveHoliday?.displayName ?: prefs.colorPalette.label)
        },
        onBack = onBack
    ) {
        item(key = "appearance_display_mode") {
            SettingsSectionCard(title = "Display Mode") {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    AppThemeMode.entries.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            selected = prefs.themeMode == mode,
                            onClick = { onSelectThemeMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = AppThemeMode.entries.size),
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}")
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // UI Style Picker (Material 3, OneUI, Frosted Glass, Liquid Glass)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "UI Style",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Customize card geometry, depth, and surface translucency across Sonder.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    val styleRows = AppUiStyle.entries.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        styleRows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowItems.forEach { style ->
                                    val isSupported = style.isSupportedOn(Build.VERSION.SDK_INT)
                                    val isSelected = isSupported && prefs.uiStyle == style
                                    val unavailableNote = style.unavailableReason(Build.VERSION.SDK_INT)
                                    val icon = when (style) {
                                        AppUiStyle.MATERIAL_3 -> Icons.Outlined.Style
                                        AppUiStyle.ONE_UI -> Icons.Outlined.Layers
                                        AppUiStyle.FROSTED_GLASS -> Icons.Outlined.BlurOn
                                        AppUiStyle.LIQUID_GLASS -> Icons.Outlined.WaterDrop
                                    }
                                    SonderStyledSubCard(
                                        shape = RoundedCornerShape(18.dp),
                                        accented = isSelected,
                                        modifier = Modifier
                                            .weight(1f)
                                            .alpha(if (isSupported) 1f else 0.48f)
                                            .clip(RoundedCornerShape(18.dp))
                                            .clickable(enabled = isSupported) { onSelectUiStyle(style) }
                                            .testTag("ui_style_${style.name.lowercase()}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = null,
                                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = "Selected",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = style.label,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                                color = if (isSupported) {
                                                    MaterialTheme.colorScheme.onSurface
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                                }
                                            )
                                            Text(
                                                text = unavailableNote ?: style.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Live Preview & Customization Sliders for Frosted Glass / Liquid Glass
                    AnimatedVisibility(visible = prefs.uiStyle.isGlassStyle) {
                        val cfg = prefs.glassStyleConfig
                        val isLiquid = prefs.uiStyle == AppUiStyle.LIQUID_GLASS
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SonderGlassPreviewCard(
                                style = prefs.uiStyle,
                                config = cfg,
                                modifier = Modifier.testTag("glass_live_preview_card")
                            )

                            GlassSliderRow(
                                label = "Transparency",
                                valueLabel = "${((1f - cfg.transparency) * 100).roundToInt()}% clear",
                                value = cfg.transparency,
                                valueRange = GlassStyleConfig.MIN_TRANSPARENCY..GlassStyleConfig.MAX_TRANSPARENCY,
                                onValueChange = { onUpdateGlassStyleConfig(cfg.copy(transparency = it)) },
                                testTagName = "glass_slider_transparency"
                            )

                            GlassSliderRow(
                                label = "Blur Intensity",
                                valueLabel = "${(cfg.blurIntensity * 100).roundToInt()}%",
                                value = cfg.blurIntensity,
                                valueRange = GlassStyleConfig.MIN_BLUR..GlassStyleConfig.MAX_BLUR,
                                onValueChange = { onUpdateGlassStyleConfig(cfg.copy(blurIntensity = it)) },
                                testTagName = "glass_slider_blur"
                            )

                            if (isLiquid) {
                                GlassSliderRow(
                                    label = "Refraction",
                                    valueLabel = "${(cfg.refractionStrength * 100).roundToInt()}%",
                                    value = cfg.refractionStrength,
                                    valueRange = 0f..1f,
                                    onValueChange = { onUpdateGlassStyleConfig(cfg.copy(refractionStrength = it)) },
                                    testTagName = "glass_slider_refraction"
                                )
                            }

                            GlassSliderRow(
                                label = "Specular Border Highlight",
                                valueLabel = "${(cfg.specularHighlight * 100).roundToInt()}%",
                                value = cfg.specularHighlight,
                                valueRange = 0f..1f,
                                onValueChange = { onUpdateGlassStyleConfig(cfg.copy(specularHighlight = it)) },
                                testTagName = "glass_slider_specular"
                            )

                            GlassSliderRow(
                                label = "Tint Strength",
                                valueLabel = "${(cfg.tintStrength * 100).roundToInt()}%",
                                value = cfg.tintStrength,
                                valueRange = 0f..1f,
                                onValueChange = { onUpdateGlassStyleConfig(cfg.copy(tintStrength = it)) },
                                testTagName = "glass_slider_tint"
                            )

                            OutlinedButton(
                                onClick = onResetGlassStyleConfig,
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .testTag("glass_reset_defaults_button")
                            ) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Reset to Defaults")
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (amoledSwitchInteractive) 1f else 0.55f),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "True Black Dark Mode (AMOLED)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (amoledSupport.isLikelySupported) {
                                amoledSupport.reason
                            } else {
                                "OLED/AMOLED display not confirmed on this device. Enable override below if your screen supports true black."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.amoledTrueBlackEnabled,
                        enabled = amoledSwitchInteractive,
                        onCheckedChange = onToggleAmoledTrueBlack,
                        modifier = Modifier.testTag("amoled_true_black_switch")
                    )
                }

                if (!amoledSupport.isLikelySupported) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Show True Black Override",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = "Allow toggling #000000 backgrounds even though panel detection was uncertain.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = prefs.amoledOverrideEnabled,
                            onCheckedChange = { overrideOn ->
                                onToggleAmoledOverride(overrideOn)
                                if (!overrideOn && prefs.amoledTrueBlackEnabled) {
                                    onToggleAmoledTrueBlack(false)
                                }
                            },
                            modifier = Modifier.testTag("amoled_override_switch")
                        )
                    }
                }
            }
        }

        item {
            SettingsSectionCard(title = "Holiday Themes") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Celebration,
                            contentDescription = null,
                            tint = if (effectiveHoliday != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Auto-Apply Seasonal Themes",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = buildString {
                                    append("Automatically applies calm seasonal palettes (overrides all themes, including Wallpaper Dynamic) during major holidays.")
                                    if (todayHoliday != null && prefs.holidayThemeOverride == null) {
                                        append(" Today matches ${todayHoliday.displayName}.")
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = prefs.holidayThemesAutoEnabled,
                        onCheckedChange = onToggleHolidayThemesAuto,
                        modifier = Modifier.testTag("holiday_themes_auto_switch")
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text(
                    text = "Preview or Force a Holiday Theme",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = prefs.holidayThemeOverride == null,
                        onClick = { onSelectHolidayThemeOverride(null) },
                        label = {
                            Text(
                                if (prefs.holidayThemesAutoEnabled) "Auto" else "None"
                            )
                        },
                        modifier = Modifier.testTag("holiday_override_auto")
                    )
                    HolidayThemeId.entries.forEach { holiday ->
                        val isSelected = prefs.holidayThemeOverride == holiday
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSelectHolidayThemeOverride(holiday) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color(holiday.swatchHex))
                                )
                            },
                            label = { Text(holiday.displayName) },
                            modifier = Modifier.testTag("holiday_override_${holiday.name.lowercase()}")
                        )
                    }
                }
            }
        }

        item {
            SettingsSectionCard(title = "Color Theme") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ColorPaletteTheme.entries.forEach { palette ->
                        val isDynamicItem = palette == ColorPaletteTheme.DYNAMIC_WALLPAPER
                        val isEnabled = !isDynamicItem || supportsDynamic
                        val isSelected = prefs.colorPalette == palette && isEnabled
                        val swatchColor = if (isDynamicItem && dynamicPrimaryColor != null) {
                            dynamicPrimaryColor
                        } else {
                            Color(palette.swatchHex)
                        }
                        SonderStyledSubCard(
                            accented = isSelected,
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (isEnabled) 1f else 0.48f)
                                .clickable(enabled = isEnabled) { onSelectColorPalette(palette) }
                                .testTag("color_theme_${palette.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = "Selected theme",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = palette.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isEnabled) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                        }
                                    )
                                    Text(
                                        text = if (isDynamicItem && !supportsDynamic) {
                                            "Requires Android 12 or higher"
                                        } else {
                                            palette.subtitle
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
private fun GlassSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    testTagName: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.testTag(testTagName)
        )
    }
}

// 4. Reminders Sub-Screen (Multiple Daily Temperature Checks + Combined Custom PHQ-9 & GAD-7 Schedule)
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RemindersSettingsScreen(
    state: SonderUiState,
    onAddTempReminder: (hour: Int, minute: Int, label: String, schedule: NotificationScheduleConfig) -> Unit,
    onUpdateTempReminder: (TemperatureReminderItem) -> Unit,
    onToggleTempReminder: (id: String, enabled: Boolean) -> Unit,
    onDeleteTempReminder: (id: String) -> Unit,
    onUpdateEveningReminder: (enabled: Boolean, hour: Int, minute: Int, schedule: NotificationScheduleConfig) -> Unit,
    onUpdateScreeningReminder: (ScreeningReminderSchedule) -> Unit,
    onSelectDefaultSound: (NotificationSoundSelection) -> Unit,
    onSelectCategorySoundOverride: (ReminderCategory, NotificationSoundSelection?) -> Unit,
    onPickCustomAudio: (ReminderCategory?) -> Unit,
    onOpenNotificationSettings: () -> Unit = {},
    onBack: () -> Unit
) {
    val prefs = state.preferences
    val schedule = prefs.screeningReminder
    val notificationsDenied =
        state.notificationPermissionStatus == NotificationPermissionStatus.DENIED_OR_DISABLED

    var showAddTempDialog by remember { mutableStateOf(false) }
    var editingTempReminder by remember { mutableStateOf<TemperatureReminderItem?>(null) }
    var showEveningTimePicker by remember { mutableStateOf(false) }
    var showEveningScheduleEditor by remember { mutableStateOf(false) }
    var showScreeningTimePicker by remember { mutableStateOf(false) }
    var showScreeningStartDatePicker by remember { mutableStateOf(false) }

    val startDatePretty = remember(schedule.startDateIso) {
        val fmt = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())
        schedule.parsedStartDate().format(fmt)
    }

    SettingsDetailScaffold(
        title = "Reminders",
        subtitle = "Dynamic check-in schedules & custom sounds",
        onBack = onBack
    ) {
        if (notificationsDenied) {
            item(key = "notifications_denied_banner") {
                SonderStyledSubCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenNotificationSettings() }
                        .testTag("reminders_notifications_denied_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Notifications are turned off in Android Settings · Tap to enable.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Card 1: Multiple Emotional Temperature Check Reminders
        item {
            SettingsSectionCard(title = "Emotional Temperature Checks") {
                Text(
                    text = "Add as many reminders as you'd like—each with its own days, per-day times, or repeat interval.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (prefs.tempReminders.isEmpty()) {
                    SonderStyledSubCard(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No temperature reminders added yet. Tap below to create one.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        prefs.tempReminders.forEachIndexed { idx, item ->
                            if (idx > 0) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("temp_reminder_row_${item.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .alpha(if (notificationsDenied) 0.48f else 1f)
                                        .clickable {
                                            if (notificationsDenied) onOpenNotificationSettings()
                                            else editingTempReminder = item
                                        }
                                        .padding(vertical = 6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Thermostat,
                                            contentDescription = null,
                                            tint = if (item.enabled && !notificationsDenied) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = formatReminderTime(item.hour, item.minute),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (item.enabled && !notificationsDenied) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                    val schedLabel = item.schedule.summaryLabel(item.hour, item.minute)
                                    Text(
                                        text = if (notificationsDenied) {
                                            "$schedLabel · Notifications off · Tap to open Settings"
                                        } else if (item.label.isNotBlank()) {
                                            "${item.label} · $schedLabel · Tap to edit"
                                        } else {
                                            "$schedLabel · Tap to edit schedule or label"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Box(modifier = Modifier.alpha(if (notificationsDenied) 0.48f else 1f)) {
                                    Switch(
                                        checked = item.enabled,
                                        enabled = !notificationsDenied,
                                        onCheckedChange = { enabled -> onToggleTempReminder(item.id, enabled) },
                                        modifier = Modifier.testTag("temp_reminder_switch_${item.id}")
                                    )
                                    if (notificationsDenied) {
                                        Box(
                                            modifier = Modifier
                                                .matchParentSize()
                                                .clickable { onOpenNotificationSettings() }
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onDeleteTempReminder(item.id) },
                                    modifier = Modifier.testTag("temp_reminder_delete_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete reminder",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                FilledTonalButton(
                    onClick = { showAddTempDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_temp_reminder_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Temperature Reminder")
                }
            }
        }

        // Card 2: End-of-Day Reflection Reminder (Dynamic Schedule)
        item {
            SettingsSectionCard(title = "End-of-Day Reflection") {
                val eveningSchedSummary = prefs.eveningReminderSchedule.summaryLabel(
                    prefs.eveningReminderHour,
                    prefs.eveningReminderMinute
                )
                ReminderToggleRow(
                    title = "Evening Check-In",
                    subtitle = "$eveningSchedSummary · Default ${formatReminderTime(prefs.eveningReminderHour, prefs.eveningReminderMinute)}",
                    checked = prefs.eveningReminderEnabled,
                    enabled = !notificationsDenied,
                    onDisabledClick = onOpenNotificationSettings,
                    onCheckedChange = { enabled ->
                        onUpdateEveningReminder(
                            enabled,
                            prefs.eveningReminderHour,
                            prefs.eveningReminderMinute,
                            prefs.eveningReminderSchedule
                        )
                    },
                    onEditTime = { showEveningTimePicker = true }
                )

                TextButton(
                    onClick = { showEveningScheduleEditor = !showEveningScheduleEditor },
                    modifier = Modifier.testTag("evening_toggle_schedule_editor")
                ) {
                    Text(
                        if (showEveningScheduleEditor) "Hide Schedule Options"
                        else "Customize Days, Per-Day Times & Frequency"
                    )
                }

                AnimatedVisibility(visible = showEveningScheduleEditor) {
                    DynamicScheduleEditor(
                        baseHour = prefs.eveningReminderHour,
                        baseMinute = prefs.eveningReminderMinute,
                        schedule = prefs.eveningReminderSchedule,
                        onScheduleChange = { updatedSched ->
                            onUpdateEveningReminder(
                                prefs.eveningReminderEnabled,
                                prefs.eveningReminderHour,
                                prefs.eveningReminderMinute,
                                updatedSched
                            )
                        },
                        testTagPrefix = "evening_sched"
                    )
                }
            }
        }

        // Card 3: Notification Sounds (10 Built-In + Custom Audio Import)
        item {
            NotificationSoundsCard(
                soundSettings = prefs.notificationSoundSettings,
                onSelectDefaultSound = onSelectDefaultSound,
                onSelectCategoryOverride = onSelectCategorySoundOverride,
                onPickCustomAudio = onPickCustomAudio
            )
        }

        // Card 3: Combined Custom PHQ-9 & GAD-7 Check-In Reminder
        item {
            SettingsSectionCard(title = "PHQ-9 & GAD-7 Check-Ins") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (notificationsDenied) 0.48f else 1f)
                        .let { mod ->
                            if (notificationsDenied) mod.clickable { onOpenNotificationSettings() } else mod
                        },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    ) {
                        Text(
                            text = "Scheduled Screening Reminder",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (notificationsDenied) {
                                "Notifications are off · Tap to open Android Settings."
                            } else {
                                "Combined reminder for your PHQ-9 & GAD-7 check-ins."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box {
                        Switch(
                            checked = schedule.enabled,
                            enabled = !notificationsDenied,
                            onCheckedChange = { enabled ->
                                onUpdateScreeningReminder(schedule.copy(enabled = enabled))
                            },
                            modifier = Modifier.testTag("screening_reminder_switch")
                        )
                        if (notificationsDenied) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clickable { onOpenNotificationSettings() }
                            )
                        }
                    }
                }

                // Live Next Check-In Banner
                SonderStyledSubCard(
                    accented = schedule.enabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("screening_next_checkin_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EventRepeat,
                            contentDescription = null,
                            tint = if (schedule.enabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (schedule.enabled) "Next Check-In" else "Schedule Paused",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (schedule.enabled) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Text(
                                text = if (schedule.enabled) {
                                    "${schedule.formattedNextCheckIn()} · ${schedule.frequencyDisplayLabel()}"
                                } else {
                                    "Turn on above to activate your ${schedule.frequencyDisplayLabel().lowercase(Locale.getDefault())} reminder."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Time & Start Date Controls
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (schedule.enabled) 1f else 0.58f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SonderStyledSubCard(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showScreeningTimePicker = true }
                                .testTag("screening_reminder_time_button")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.Schedule,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Time",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = formatReminderTime(schedule.hour, schedule.minute),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        SonderStyledSubCard(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showScreeningStartDatePicker = true }
                                .testTag("screening_reminder_start_date_button")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.CalendarMonth,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Start Date",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = startDatePretty,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Frequency Selector
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Frequency",
                            style = MaterialTheme.typography.labelLarge
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ScreeningReminderFrequency.entries.forEach { freq ->
                                FilterChip(
                                    selected = schedule.frequency == freq,
                                    onClick = {
                                        val defaultInterval = when (freq) {
                                            ScreeningReminderFrequency.CUSTOM_DAYS ->
                                                schedule.customIntervalValue.coerceIn(1, 365)
                                            ScreeningReminderFrequency.CUSTOM_WEEKS ->
                                                schedule.customIntervalValue.coerceIn(1, 52)
                                            else -> schedule.customIntervalValue
                                        }
                                        onUpdateScreeningReminder(
                                            schedule.copy(
                                                frequency = freq,
                                                customIntervalValue = defaultInterval
                                            )
                                        )
                                    },
                                    label = { Text(freq.label) },
                                    modifier = Modifier.testTag("screening_freq_${freq.name.lowercase()}")
                                )
                            }
                        }
                    }

                    // Custom Interval Stepper for Custom (Days) / Custom (Weeks)
                    if (schedule.frequency == ScreeningReminderFrequency.CUSTOM_DAYS ||
                        schedule.frequency == ScreeningReminderFrequency.CUSTOM_WEEKS
                    ) {
                        val isWeeks = schedule.frequency == ScreeningReminderFrequency.CUSTOM_WEEKS
                        val maxVal = if (isWeeks) 52 else 365
                        val currentVal = schedule.customIntervalValue.coerceIn(1, maxVal)
                        val unitLabel = if (isWeeks) {
                            if (currentVal == 1) "week" else "weeks"
                        } else {
                            if (currentVal == 1) "day" else "days"
                        }
                        SonderStyledSubCard(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "Repeat Interval",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Every $currentVal $unitLabel",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            val updated = (currentVal - 1).coerceAtLeast(1)
                                            onUpdateScreeningReminder(schedule.copy(customIntervalValue = updated))
                                        },
                                        enabled = currentVal > 1,
                                        modifier = Modifier.testTag("screening_interval_minus")
                                    ) {
                                        Icon(Icons.Default.Remove, contentDescription = "Decrease interval")
                                    }
                                    Text(
                                        text = "$currentVal",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp)
                                    )
                                    IconButton(
                                        onClick = {
                                            val updated = (currentVal + 1).coerceAtMost(maxVal)
                                            onUpdateScreeningReminder(schedule.copy(customIntervalValue = updated))
                                        },
                                        enabled = currentVal < maxVal,
                                        modifier = Modifier.testTag("screening_interval_plus")
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Increase interval")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Add Temperature Reminder Dialog
    if (showAddTempDialog) {
        TemperatureReminderEditorDialog(
            title = "Add Temperature Reminder",
            initialHour = 10,
            initialMinute = 0,
            initialLabel = "",
            initialSchedule = NotificationScheduleConfig(),
            confirmLabel = "Add",
            onConfirm = { hour, minute, label, sched ->
                onAddTempReminder(hour, minute, label, sched)
                showAddTempDialog = false
            },
            onDismiss = { showAddTempDialog = false }
        )
    }

    // Edit Existing Temperature Reminder Dialog
    editingTempReminder?.let { existing ->
        TemperatureReminderEditorDialog(
            title = "Edit Temperature Reminder",
            initialHour = existing.hour,
            initialMinute = existing.minute,
            initialLabel = existing.label,
            initialSchedule = existing.schedule,
            confirmLabel = "Save",
            onConfirm = { hour, minute, label, sched ->
                onUpdateTempReminder(
                    existing.copy(
                        hour = hour,
                        minute = minute,
                        label = label,
                        schedule = sched,
                        enabled = true
                    )
                )
                editingTempReminder = null
            },
            onDismiss = { editingTempReminder = null }
        )
    }

    // Evening Reminder Time Picker
    if (showEveningTimePicker) {
        val pickerState = rememberTimePickerState(
            initialHour = prefs.eveningReminderHour,
            initialMinute = prefs.eveningReminderMinute
        )
        AlertDialog(
            onDismissRequest = { showEveningTimePicker = false },
            title = { Text("Evening Reflection Default Time") },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateEveningReminder(
                            true,
                            pickerState.hour,
                            pickerState.minute,
                            prefs.eveningReminderSchedule
                        )
                        showEveningTimePicker = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEveningTimePicker = false }) { Text("Cancel") }
            }
        )
    }

    // Screening Reminder Time Picker
    if (showScreeningTimePicker) {
        val pickerState = rememberTimePickerState(
            initialHour = schedule.hour,
            initialMinute = schedule.minute
        )
        AlertDialog(
            onDismissRequest = { showScreeningTimePicker = false },
            title = { Text("PHQ-9 & GAD-7 Reminder Time") },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateScreeningReminder(
                            schedule.copy(
                                hour = pickerState.hour,
                                minute = pickerState.minute,
                                enabled = true
                            )
                        )
                        showScreeningTimePicker = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showScreeningTimePicker = false }) { Text("Cancel") }
            }
        )
    }

    // Screening Reminder Start Date Picker
    if (showScreeningStartDatePicker) {
        val initialMillis = schedule.parsedStartDate()
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showScreeningStartDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            onUpdateScreeningReminder(
                                schedule.copy(
                                    startDateIso = picked.format(DateTimeFormatter.ISO_LOCAL_DATE),
                                    enabled = true
                                )
                            )
                        }
                        showScreeningStartDatePicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showScreeningStartDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TemperatureReminderEditorDialog(
    title: String,
    initialHour: Int,
    initialMinute: Int,
    initialLabel: String,
    initialSchedule: NotificationScheduleConfig,
    confirmLabel: String,
    onConfirm: (hour: Int, minute: Int, label: String, schedule: NotificationScheduleConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val pickerState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute
    )
    var labelDraft by remember { mutableStateOf(initialLabel) }
    var scheduleDraft by remember { mutableStateOf(initialSchedule) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TimePicker(state = pickerState)
                OutlinedTextField(
                    value = labelDraft,
                    onValueChange = { labelDraft = it },
                    label = { Text("Label (optional)") },
                    placeholder = { Text("e.g., Morning Check, Afternoon Pause") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("temp_reminder_label_input")
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                DynamicScheduleEditor(
                    baseHour = pickerState.hour,
                    baseMinute = pickerState.minute,
                    schedule = scheduleDraft,
                    onScheduleChange = { scheduleDraft = it },
                    testTagPrefix = "temp_sched"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(pickerState.hour, pickerState.minute, labelDraft.trim(), scheduleDraft)
                },
                modifier = Modifier.testTag("temp_reminder_dialog_confirm")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// 5. Privacy & Security Sub-Screen
@Composable
fun PrivacySecuritySettingsScreen(
    state: SonderUiState,
    onSelectAppLockMethod: (AppLockMethod) -> Unit,
    onSetPin: (String, AppLockMethod) -> Unit,
    onDisableAppLock: () -> Unit,
    onToggleHideContentInRecents: (Boolean) -> Unit,
    onVerifyPin: suspend (String) -> Boolean,
    onRequestDeviceSecurityAuth: (title: String, subtitle: String, onSuccess: () -> Unit) -> Unit,
    onBack: () -> Unit
) {
    val prefs = state.preferences
    val capability = state.deviceAuthCapability
    var pinSetupTargetMethod by remember { mutableStateOf<AppLockMethod?>(null) }
    var pendingPinVerificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun applyTargetLockMethod(target: AppLockMethod) {
        when (target) {
            AppLockMethod.NONE -> onDisableAppLock()
            AppLockMethod.DEVICE_SECURITY -> {
                onRequestDeviceSecurityAuth(
                    "Enable Device Security",
                    "Confirm with Fingerprint, Face, or your Device PIN to lock Sonder."
                ) {
                    onSelectAppLockMethod(AppLockMethod.DEVICE_SECURITY)
                }
            }
            AppLockMethod.APP_PIN -> {
                if (prefs.hasAppPinConfigured) {
                    onSelectAppLockMethod(AppLockMethod.APP_PIN)
                } else {
                    pinSetupTargetMethod = AppLockMethod.APP_PIN
                }
            }
            AppLockMethod.DEVICE_AND_PIN -> {
                onRequestDeviceSecurityAuth(
                    "Enable Device Security + Passcode",
                    "Confirm your device security first, then pair with your 4-digit fallback passcode."
                ) {
                    if (prefs.hasAppPinConfigured) {
                        onSelectAppLockMethod(AppLockMethod.DEVICE_AND_PIN)
                    } else {
                        pinSetupTargetMethod = AppLockMethod.DEVICE_AND_PIN
                    }
                }
            }
        }
    }

    fun gateExistingLockThen(action: () -> Unit) {
        if (!prefs.isAppLockEnabled) {
            action()
            return
        }
        val useDeviceGate = (prefs.appLockMethod == AppLockMethod.DEVICE_SECURITY ||
            prefs.appLockMethod == AppLockMethod.DEVICE_AND_PIN) && capability.isAvailable
        if (useDeviceGate) {
            onRequestDeviceSecurityAuth(
                "Verify Your Identity",
                "Authenticate before changing Sonder's App Lock settings.",
                action
            )
        } else if (prefs.hasAppPinConfigured) {
            pendingPinVerificationAction = action
        } else {
            action()
        }
    }

    SettingsDetailScaffold(
        title = "Privacy & Security",
        subtitle = prefs.appLockMethod.label,
        onBack = onBack
    ) {
        item {
            SettingsSectionCard(title = "App Lock") {
                SonderStyledSubCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (capability.hasBiometrics) {
                                Icons.Outlined.Fingerprint
                            } else {
                                Icons.Outlined.Security
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = capability.summaryLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                AppLockMethod.entries.forEach { method ->
                    val requiresDeviceSec = method == AppLockMethod.DEVICE_SECURITY ||
                        method == AppLockMethod.DEVICE_AND_PIN
                    val enabled = !requiresDeviceSec || capability.isAvailable
                    val selected = prefs.appLockMethod == method

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (enabled) 1f else 0.5f)
                            .clickable(enabled = enabled && !selected) {
                                gateExistingLockThen { applyTargetLockMethod(method) }
                            }
                            .padding(vertical = 4.dp)
                            .testTag("app_lock_method_${method.name.lowercase()}"),
                        verticalAlignment = Alignment.Top
                    ) {
                        RadioButton(
                            selected = selected,
                            enabled = enabled,
                            onClick = {
                                if (!selected) {
                                    gateExistingLockThen { applyTargetLockMethod(method) }
                                }
                            }
                        )
                        Column(modifier = Modifier.padding(top = 8.dp)) {
                            Text(method.label, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (!enabled) {
                                    "Set up a screen lock or biometric in Android Settings to use this option."
                                } else {
                                    method.description
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (prefs.hasAppPinConfigured) {
                    OutlinedButton(
                        onClick = {
                            gateExistingLockThen {
                                pinSetupTargetMethod = if (prefs.appLockMethod == AppLockMethod.DEVICE_AND_PIN) {
                                    AppLockMethod.DEVICE_AND_PIN
                                } else {
                                    AppLockMethod.APP_PIN
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("change_pin_button")
                    ) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Change 4-Digit Passcode")
                    }
                }
            }
        }

        item {
            SettingsSectionCard(title = "Screen Privacy") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hide Sonder in Recents", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Masks your journal preview in the Android app switcher while App Lock is on.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.hideContentInRecents,
                        onCheckedChange = onToggleHideContentInRecents,
                        enabled = prefs.isAppLockEnabled,
                        modifier = Modifier.testTag("hide_recents_switch")
                    )
                }
            }
        }
    }

    pinSetupTargetMethod?.let { target ->
        PinSetupDialog(
            isUpdating = prefs.hasAppPinConfigured,
            onPinConfirmed = { newPin ->
                onSetPin(newPin, target)
                pinSetupTargetMethod = null
            },
            onDismiss = { pinSetupTargetMethod = null }
        )
    }

    pendingPinVerificationAction?.let { pendingAction ->
        PinVerifyDialog(
            title = "Verify Passcode",
            subtitle = "Enter your current 4-digit passcode to update App Lock settings.",
            onVerifyPin = onVerifyPin,
            onVerified = {
                pendingPinVerificationAction = null
                pendingAction()
            },
            onDismiss = { pendingPinVerificationAction = null }
        )
    }
}

@Composable
private fun ReminderToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onEditTime: () -> Unit,
    enabled: Boolean = true,
    onDisabledClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.48f),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = { if (enabled) onEditTime() else onDisabledClick?.invoke() })
                .padding(vertical = 4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Outlined.Notifications,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = if (enabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Text(title, style = MaterialTheme.typography.titleSmall)
            }
            Text(
                text = if (enabled) {
                    "$subtitle · Tap to change time"
                } else {
                    "Notifications off · Tap to open Android Settings"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box {
            Switch(
                checked = checked,
                enabled = enabled,
                onCheckedChange = onCheckedChange
            )
            if (!enabled && onDisabledClick != null) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable { onDisabledClick() }
                )
            }
        }
    }
}

private fun formatReminderTime(hour: Int, minute: Int): String {
    val amPm = if (hour < 12) "AM" else "PM"
    val h12 = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    return String.format(Locale.getDefault(), "%d:%02d %s", h12, minute, amPm)
}

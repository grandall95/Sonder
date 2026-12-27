package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BuiltInNotificationSound
import com.example.data.model.DayTimeSlot
import com.example.data.model.NotificationScheduleConfig
import com.example.data.model.NotificationScheduleMode
import com.example.data.model.NotificationSoundSelection
import com.example.data.model.NotificationSoundSettings
import com.example.data.model.NotificationSoundType
import com.example.data.model.ReminderCategory
import com.example.data.reminder.NotificationSoundManager
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun DynamicScheduleEditor(
    baseHour: Int,
    baseMinute: Int,
    schedule: NotificationScheduleConfig,
    onScheduleChange: (NotificationScheduleConfig) -> Unit,
    testTagPrefix: String = "dyn_sched"
) {
    var editingDayOfWeek by remember { mutableStateOf<Int?>(null) }
    var showStartDatePicker by remember { mutableStateOf(false) }

    val startDatePretty = remember(schedule.startDateIso) {
        val fmt = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())
        schedule.parsedStartDate().format(fmt)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Schedule",
            style = MaterialTheme.typography.labelLarge
        )
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                NotificationScheduleMode.entries.forEach { mode ->
                    val isSelected = schedule.mode == mode
                    Surface(
                        shape = CircleShape,
                        color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else androidx.compose.ui.graphics.Color.Transparent,
                        contentColor = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .weight(if (mode == NotificationScheduleMode.DAILY) 0.78f else 1.11f)
                            .clip(CircleShape)
                            .heightIn(min = 42.dp)
                            .clickable { onScheduleChange(schedule.copy(mode = mode)) }
                            .testTag("${testTagPrefix}_mode_${mode.name.lowercase()}")
                    ) {
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = schedule.mode == NotificationScheduleMode.CUSTOM_DAYS) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Days of Week",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    (1..7).forEach { dow ->
                        val isOn = dow in schedule.normalizedDays
                        FilterChip(
                            selected = isOn,
                            onClick = {
                                val nextDays = schedule.normalizedDays.toMutableSet()
                                if (isOn && nextDays.size > 1) {
                                    nextDays.remove(dow)
                                } else {
                                    nextDays.add(dow)
                                }
                                onScheduleChange(schedule.copy(enabledDaysOfWeek = nextDays))
                            },
                            label = { Text(NotificationScheduleConfig.shortDayLabel(dow)) },
                            modifier = Modifier.testTag("${testTagPrefix}_day_$dow")
                        )
                    }
                }

                // Optional per-day time overrides
                Text(
                    text = "Per-Day Times (optional — tap a day to customize)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    schedule.normalizedDays.sorted().forEach { dow ->
                        val override = schedule.perDayTimes[dow]
                        val slot = schedule.timeForDay(dow, baseHour, baseMinute)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (override != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingDayOfWeek = dow }
                                .testTag("${testTagPrefix}_day_time_$dow")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Schedule,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = if (override != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = NotificationScheduleConfig.shortDayLabel(dow),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (override != null) slot.formatted() else "${slot.formatted()} (default)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (override != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (override != null) {
                                        TextButton(
                                            onClick = {
                                                onScheduleChange(schedule.copy(perDayTimes = schedule.perDayTimes - dow))
                                            }
                                        ) {
                                            Text("Reset")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = schedule.mode == NotificationScheduleMode.EVERY_N_DAYS) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Repeat Every",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (schedule.safeIntervalDays == 1) "Every day" else "Every ${schedule.safeIntervalDays} days",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    onScheduleChange(schedule.copy(intervalDays = (schedule.safeIntervalDays - 1).coerceAtLeast(1)))
                                },
                                enabled = schedule.safeIntervalDays > 1
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Decrease interval")
                            }
                            Text(
                                text = "${schedule.safeIntervalDays}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )
                            IconButton(
                                onClick = {
                                    onScheduleChange(schedule.copy(intervalDays = (schedule.safeIntervalDays + 1).coerceAtMost(365)))
                                },
                                enabled = schedule.safeIntervalDays < 365
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Increase interval")
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showStartDatePicker = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "Anchor / Start Date",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = startDatePretty,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // Live next reminder preview
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Next: ${schedule.formattedNextOccurrence(baseHour, baseMinute)} · ${schedule.summaryLabel(baseHour, baseMinute)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }

    editingDayOfWeek?.let { dow ->
        val current = schedule.timeForDay(dow, baseHour, baseMinute)
        val pickerState = rememberTimePickerState(
            initialHour = current.safeHour,
            initialMinute = current.safeMinute
        )
        AlertDialog(
            onDismissRequest = { editingDayOfWeek = null },
            title = { Text("${NotificationScheduleConfig.shortDayLabel(dow)} Time") },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                Button(
                    onClick = {
                        val updatedMap = schedule.perDayTimes + (dow to DayTimeSlot(pickerState.hour, pickerState.minute))
                        onScheduleChange(schedule.copy(perDayTimes = updatedMap))
                        editingDayOfWeek = null
                    }
                ) { Text("Set Time") }
            },
            dismissButton = {
                TextButton(onClick = { editingDayOfWeek = null }) { Text("Cancel") }
            }
        )
    }

    if (showStartDatePicker) {
        val initialMillis = schedule.parsedStartDate()
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showStartDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            onScheduleChange(schedule.copy(startDateIso = picked.format(DateTimeFormatter.ISO_LOCAL_DATE)))
                        }
                        showStartDatePicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showStartDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
internal fun NotificationSoundsCard(
    soundSettings: NotificationSoundSettings,
    onSelectDefaultSound: (NotificationSoundSelection) -> Unit,
    onSelectCategoryOverride: (ReminderCategory, NotificationSoundSelection?) -> Unit,
    onPickCustomAudio: (ReminderCategory?) -> Unit
) {
    var pickerTarget by remember { mutableStateOf<SoundPickerTarget?>(null) }

    DisposableEffect(Unit) {
        onDispose { NotificationSoundManager.stopPreview() }
    }

    SettingsSectionCard(title = "Notification Sounds") {
        Text(
            text = "Choose from 10 calm built-in chimes or import your own audio file (MP3, WAV, OGG, M4A · up to 5 MB). Custom audio files stay private on this device.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        SoundTargetRow(
            title = "Default Sound (All Reminders)",
            value = soundSettings.defaultSound.displayLabel,
            isOverride = false,
            onClick = { pickerTarget = SoundPickerTarget.Default }
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Text(
            text = "Category Overrides",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        ReminderCategory.entries.forEach { category ->
            val override = soundSettings.overrideFor(category)
            SoundTargetRow(
                title = category.label,
                value = override?.displayLabel ?: "Using default (${soundSettings.defaultSound.displayLabel})",
                isOverride = override != null,
                onClick = { pickerTarget = SoundPickerTarget.Category(category) }
            )
        }
    }

    pickerTarget?.let { target ->
        val categoryOrNull = (target as? SoundPickerTarget.Category)?.category
        val currentSelection = when (target) {
            SoundPickerTarget.Default -> soundSettings.defaultSound
            is SoundPickerTarget.Category -> soundSettings.overrideFor(target.category)
        }
        NotificationSoundPickerDialog(
            title = when (target) {
                SoundPickerTarget.Default -> "Default Notification Sound"
                is SoundPickerTarget.Category -> "${target.category.label} Sound"
            },
            allowUseDefault = target is SoundPickerTarget.Category,
            defaultLabel = soundSettings.defaultSound.displayLabel,
            currentSelection = currentSelection,
            onSelect = { chosen ->
                NotificationSoundManager.stopPreview()
                when (target) {
                    SoundPickerTarget.Default -> {
                        if (chosen != null) onSelectDefaultSound(chosen)
                    }
                    is SoundPickerTarget.Category -> {
                        onSelectCategoryOverride(target.category, chosen)
                    }
                }
                pickerTarget = null
            },
            onImportCustomAudio = {
                NotificationSoundManager.stopPreview()
                pickerTarget = null
                onPickCustomAudio(categoryOrNull)
            },
            onDismiss = {
                NotificationSoundManager.stopPreview()
                pickerTarget = null
            }
        )
    }
}

private sealed interface SoundPickerTarget {
    data object Default : SoundPickerTarget
    data class Category(val category: ReminderCategory) : SoundPickerTarget
}

@Composable
private fun SoundTargetRow(
    title: String,
    value: String,
    isOverride: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isOverride) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (isOverride) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.LibraryMusic,
                contentDescription = null,
                tint = if (isOverride) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isOverride) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "Change",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun NotificationSoundPickerDialog(
    title: String,
    allowUseDefault: Boolean,
    defaultLabel: String,
    currentSelection: NotificationSoundSelection?,
    onSelect: (NotificationSoundSelection?) -> Unit,
    onImportCustomAudio: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var playingKey by remember { mutableStateOf<String?>(null) }

    fun togglePreview(key: String, selection: NotificationSoundSelection) {
        if (playingKey == key) {
            NotificationSoundManager.stopPreview()
            playingKey = null
        } else {
            playingKey = key
            NotificationSoundManager.previewSound(context, selection, key) {
                if (playingKey == key) playingKey = null
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (allowUseDefault) {
                    SoundOptionRow(
                        label = "Use Default ($defaultLabel)",
                        subtitle = "Follows your global reminder sound",
                        selected = currentSelection == null,
                        isPlaying = false,
                        showPreview = false,
                        onSelect = { onSelect(null) },
                        onTogglePreview = {}
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                SoundOptionRow(
                    label = "System Default",
                    subtitle = "Uses your phone's notification tone",
                    selected = currentSelection?.type == NotificationSoundType.SYSTEM_DEFAULT,
                    isPlaying = playingKey == "sys_default",
                    showPreview = true,
                    onSelect = { onSelect(NotificationSoundSelection.SystemDefault) },
                    onTogglePreview = { togglePreview("sys_default", NotificationSoundSelection.SystemDefault) }
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text(
                    text = "Built-In Sonder Chimes (10)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp)
                )

                BuiltInNotificationSound.entries.forEach { sound ->
                    val sel = NotificationSoundSelection.builtIn(sound)
                    val key = "builtin_${sound.name}"
                    SoundOptionRow(
                        label = sound.displayName,
                        subtitle = sound.description,
                        selected = currentSelection?.type == NotificationSoundType.BUILT_IN &&
                            currentSelection.builtInSound == sound,
                        isPlaying = playingKey == key,
                        showPreview = true,
                        onSelect = { onSelect(sel) },
                        onTogglePreview = { togglePreview(key, sel) }
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                if (currentSelection?.type == NotificationSoundType.CUSTOM_FILE) {
                    val key = "custom_current"
                    SoundOptionRow(
                        label = currentSelection.displayLabel,
                        subtitle = "Imported audio file",
                        selected = true,
                        isPlaying = playingKey == key,
                        showPreview = true,
                        onSelect = { onSelect(currentSelection) },
                        onTogglePreview = { togglePreview(key, currentSelection) }
                    )
                }

                FilledTonalButton(
                    onClick = onImportCustomAudio,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .testTag("import_custom_sound_button")
                ) {
                    Icon(Icons.Outlined.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Import Your Own Sound…")
                }
            }
        },
        confirmButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun SoundOptionRow(
    label: String,
    subtitle: String,
    selected: Boolean,
    isPlaying: Boolean,
    showPreview: Boolean,
    onSelect: () -> Unit,
    onTogglePreview: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onSelect)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (showPreview) {
            IconButton(onClick = onTogglePreview) {
                Icon(
                    imageVector = if (isPlaying) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                    contentDescription = if (isPlaying) "Stop preview" else "Preview $label",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

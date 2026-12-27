package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ai.WellnessAiEngine
import com.example.data.model.AiModelLabelFormatter
import com.example.data.model.AiThinkingLevel
import com.example.data.model.CustomAiProvider
import com.example.data.model.CustomProviderTuning
import com.example.data.model.tuningCapabilities
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Collapsible Advanced / Expert tuning panel shown inside Custom AI Model (BYOK) settings,
 * dynamically displaying only controls supported by the selected provider.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CustomAiAdvancedTuningSection(
    provider: CustomAiProvider,
    tuning: CustomProviderTuning,
    aiAssistantName: String = AiModelLabelFormatter.DEFAULT_AI_NAME,
    allowEmojis: Boolean = true,
    onTuningChange: (CustomProviderTuning) -> Unit
) {
    val caps = provider.tuningCapabilities
    var expanded by remember(provider) { mutableStateOf(false) }
    var maxTokensDraft by remember(provider, tuning.maxOutputTokens) {
        mutableStateOf(tuning.maxOutputTokens?.toString().orEmpty())
    }
    val defaultPromptPreview = remember(aiAssistantName, allowEmojis) {
        WellnessAiEngine.buildPreviewableDefaultJournalPrompt(
            aiName = aiAssistantName,
            allowEmojis = allowEmojis
        )
    }

    val overrideCount = tuning.activeOverrideCount

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (overrideCount > 0) 1.5.dp else 1.dp,
            color = if (overrideCount > 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("advanced_tuning_container")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("advanced_tuning_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = null,
                        tint = if (overrideCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "Advanced / Expert Tuning",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (overrideCount > 0) {
                                "$overrideCount custom override${if (overrideCount == 1) "" else "s"} for ${provider.shortName}"
                            } else {
                                "Using ${provider.shortName} defaults (tap to customize)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (overrideCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse tuning" else "Expand tuning"
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // 1. Conversational System Prompt Editing
                    if (caps.supportsCustomPrompt) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Conversational System Prompt",
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    TextButton(
                                        onClick = {
                                            onTuningChange(
                                                tuning.copy(
                                                    customSystemPrompt = defaultPromptPreview
                                                )
                                            )
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("tuning_load_default_prompt_button")
                                    ) {
                                        Text(
                                            text = "Load Default",
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Clip
                                        )
                                    }
                                    if (tuning.customSystemPrompt.isNotBlank()) {
                                        TextButton(
                                            onClick = {
                                                onTuningChange(
                                                    tuning.copy(
                                                        customSystemPrompt = "",
                                                        overrideSafetyFooter = false
                                                    )
                                                )
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("tuning_clear_prompt_button")
                                        ) {
                                            Text(
                                                text = "Clear",
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }

                            if (tuning.customSystemPrompt.isBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("tuning_default_prompt_preview")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Active Sonder Default Prompt (safety guidance protected & always appended)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = defaultPromptPreview,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = tuning.customSystemPrompt,
                                onValueChange = { onTuningChange(tuning.copy(customSystemPrompt = it)) },
                                label = { Text("Custom Prompt (blank = Sonder default)") },
                                placeholder = { Text("Tap Load Default to start editing Sonder's prompt…") },
                                supportingText = {
                                    Text("Applies to Conversational journaling only. The non-diagnostic & 988 safety footer stays protected automatically unless overridden.")
                                },
                                minLines = 3,
                                maxLines = 8,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tuning_system_prompt_input")
                            )

                            if (tuning.customSystemPrompt.isNotBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = "Keep Safety & Crisis Footer",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = if (tuning.overrideSafetyFooter) {
                                                "Override active — custom prompt replaces Sonder's non-diagnostic & 988 guidance."
                                            } else {
                                                "Recommended — appends Sonder's non-diagnostic & 988 support guidance automatically."
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (tuning.overrideSafetyFooter) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                    Switch(
                                        checked = !tuning.overrideSafetyFooter,
                                        onCheckedChange = { keep ->
                                            onTuningChange(tuning.copy(overrideSafetyFooter = !keep))
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // 2. Temperature
                    if (caps.supportsTemperature) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Temperature",
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = tuning.temperature?.let {
                                            String.format(Locale.US, "%.2f", it)
                                        } ?: "Provider Default",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    if (tuning.temperature != null) {
                                        TextButton(
                                            onClick = { onTuningChange(tuning.copy(temperature = null)) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "Reset",
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                            Slider(
                                value = tuning.temperature ?: 0.7f,
                                onValueChange = { raw ->
                                    val snapped = ((raw * 20f).roundToInt() / 20f)
                                        .coerceIn(caps.minTemperature, caps.maxTemperature)
                                    onTuningChange(tuning.copy(temperature = snapped))
                                },
                                valueRange = caps.minTemperature..caps.maxTemperature,
                                modifier = Modifier.testTag("tuning_temperature_slider")
                            )
                            Text(
                                text = "Lower = more focused & steady · Higher = more creative & varied. Some reasoning models ignore custom temperature.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // 3. Top-P
                    if (caps.supportsTopP) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Top-P (Nucleus Sampling)",
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = tuning.topP?.let {
                                            String.format(Locale.US, "%.2f", it)
                                        } ?: "Provider Default",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    if (tuning.topP != null) {
                                        TextButton(
                                            onClick = { onTuningChange(tuning.copy(topP = null)) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "Reset",
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                            Slider(
                                value = tuning.topP ?: 0.95f,
                                onValueChange = { raw ->
                                    val snapped = ((raw * 20f).roundToInt() / 20f).coerceIn(0f, 1f)
                                    onTuningChange(tuning.copy(topP = snapped))
                                },
                                valueRange = 0f..1f
                            )
                        }
                    }

                    // 4. Max Output Tokens
                    if (caps.supportsMaxOutputTokens) {
                        OutlinedTextField(
                            value = maxTokensDraft,
                            onValueChange = { input ->
                                val digits = input.filter { it.isDigit() }.take(5)
                                maxTokensDraft = digits
                                val parsed = digits.toIntOrNull()?.takeIf { it > 0 }?.coerceIn(64, 65536)
                                onTuningChange(tuning.copy(maxOutputTokens = parsed))
                            },
                            label = { Text("Max Output Tokens (optional)") },
                            placeholder = { Text("Provider default") },
                            supportingText = { Text("Leave blank for provider default. Avoid tiny caps on reasoning models.") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // 5. Thinking / Reasoning Controls (only when supported by provider)
                    if (caps.supportsThinking) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Thinking / Reasoning",
                                style = MaterialTheme.typography.labelLarge
                            )

                            if (caps.supportsThinkingToggle) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = "Enable Thinking Mode",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = when (tuning.thinkingEnabled) {
                                                null -> "Provider default"
                                                true -> "Enabled — deeper reasoning before replying"
                                                false -> "Disabled — faster, direct replies"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = tuning.thinkingEnabled ?: true,
                                        onCheckedChange = { enabled ->
                                            val nextLevel = if (!enabled && AiThinkingLevel.OFF in caps.supportedThinkingLevels) {
                                                AiThinkingLevel.OFF
                                            } else if (enabled && tuning.thinkingLevel == AiThinkingLevel.OFF) {
                                                AiThinkingLevel.DEFAULT
                                            } else {
                                                tuning.thinkingLevel
                                            }
                                            onTuningChange(tuning.copy(thinkingEnabled = enabled, thinkingLevel = nextLevel))
                                        }
                                    )
                                }
                            }

                            if (caps.supportedThinkingLevels.isNotEmpty()) {
                                Text(
                                    text = "Thinking / Reasoning Level",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    caps.supportedThinkingLevels.forEach { level ->
                                        FilterChip(
                                            selected = tuning.thinkingLevel == level,
                                            onClick = {
                                                val nextEnabled = when (level) {
                                                    AiThinkingLevel.OFF -> false
                                                    AiThinkingLevel.DEFAULT -> null
                                                    else -> if (caps.supportsThinkingToggle) true else tuning.thinkingEnabled
                                                }
                                                onTuningChange(
                                                    tuning.copy(
                                                        thinkingLevel = level,
                                                        thinkingEnabled = nextEnabled
                                                    )
                                                )
                                            },
                                            label = { Text(level.label) },
                                            modifier = Modifier.testTag("tuning_thinking_${level.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (overrideCount > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = {
                                    maxTokensDraft = ""
                                    onTuningChange(CustomProviderTuning())
                                },
                                modifier = Modifier.testTag("tuning_reset_all_button")
                            ) {
                                Text("Reset All Tuning to Defaults")
                            }
                        }
                    }
                }
            }
        }
    }
}

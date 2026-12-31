package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ai.NanoAvailability
import com.example.data.model.AiEngineMode
import com.example.data.model.AiEngineSource
import com.example.ui.SonderUiState
import com.example.ui.theme.SonderStyledSubCard

/**
 * Resolves the canonical status icon for the currently active AI reflection engine.
 */
fun resolveActiveAiBadgeIcon(state: SonderUiState): ImageVector {
    if (!state.preferences.isAiEnabled) return Icons.Outlined.Block
    val isCustomActive = when (state.preferences.aiEngineMode) {
        AiEngineMode.CUSTOM_BYOK -> true
        AiEngineMode.AUTO_ON_DEVICE_FIRST ->
            state.nanoAvailability !is NanoAvailability.Available &&
                state.nanoAvailability !is NanoAvailability.Downloading &&
                state.nanoAvailability !is NanoAvailability.Checking &&
                state.preferences.activeCustomConfig.isReady
        else -> false
    }
    return if (isCustomActive) Icons.Outlined.AutoAwesome else Icons.Outlined.Devices
}

/**
 * Resolves the status icon for an existing AI insight record, falling back to the active engine.
 */
fun resolveInsightAiBadgeIcon(state: SonderUiState): ImageVector {
    if (!state.preferences.isAiEnabled) return Icons.Outlined.Block
    val insight = state.trendInsight ?: return resolveActiveAiBadgeIcon(state)
    return when (insight.engineSource) {
        AiEngineSource.ON_DEVICE_NANO -> Icons.Outlined.Devices
        AiEngineSource.CUSTOM_BYOK -> Icons.Outlined.AutoAwesome
        else -> resolveActiveAiBadgeIcon(state)
    }
}

/**
 * Uniform, UI-style-aware AI status pill badge shared across Today, Journal, and Insights.
 * Adapts automatically across Material 3, OneUI, Frosted Glass, and Liquid Glass.
 */
@Composable
fun SonderAiStatusBadge(
    text: String,
    isAiEnabled: Boolean,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    maxLines: Int = 1
) {
    val iconTint = if (isAiEnabled) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val textColor = if (isAiEnabled) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    SonderStyledSubCard(
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(
                onClickLabel = "Open AI Reflection Engine settings",
                onClick = onClick
            )
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = "AI Engine Status",
                tint = iconTint,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = textColor,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

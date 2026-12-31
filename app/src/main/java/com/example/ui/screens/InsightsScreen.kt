package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.OutlinedFlag
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AssessmentType
import com.example.data.model.TrendInsight
import com.example.data.model.WellnessAssessment
import com.example.ui.SonderUiState
import com.example.ui.components.AssessmentTrendChart
import com.example.ui.components.DailyMoodPoint
import com.example.ui.components.FrequencyBarList
import com.example.ui.components.MarkdownText
import com.example.ui.components.MoodAndTemperatureChart
import java.time.LocalDate
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import com.example.ui.components.SonderFloatingNavBottomClearance
import com.example.ui.theme.LocalUiStyleMetrics
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun InsightsScreen(
    state: SonderUiState,
    onSelectWindowDays: (Int) -> Unit,
    onAnalyzeTrends: () -> Unit,
    onStartAssessment: (AssessmentType) -> Unit,
    onOpenCustomAiSetup: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onShowMessage: (String) -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val metrics = LocalUiStyleMetrics.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val cutoffKey = remember(state.trendWindowDays) {
        LocalDate.now().minusDays((state.trendWindowDays - 1).toLong())
            .format(DateTimeFormatter.ISO_LOCAL_DATE)
    }

    val windowCheckIns = remember(state.allCheckIns, cutoffKey) {
        state.allCheckIns.filter { it.dateKey >= cutoffKey }
    }
    val windowEntries = remember(state.allDailyEntries, cutoffKey) {
        state.allDailyEntries.filter { it.dateKey >= cutoffKey }
    }

    val chartPoints = remember(windowCheckIns, windowEntries) {
        val checksByDate = windowCheckIns.groupBy { it.dateKey }
        val entriesByDate = windowEntries.associateBy { it.dateKey }
        val dates = (checksByDate.keys + entriesByDate.keys).distinct().sorted()
        val labelFmt = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
        dates.map { key ->
            val checks = checksByDate[key].orEmpty()
            val entry = entriesByDate[key]
            val avgMood = when {
                entry != null && checks.isNotEmpty() ->
                    ((entry.overallMoodLevel + checks.map { it.moodLevel }.average()) / 2.0).toFloat()
                entry != null -> entry.overallMoodLevel.toFloat()
                else -> checks.map { it.moodLevel }.average().toFloat()
            }
            val avgTemp = checks.takeIf { it.isNotEmpty() }?.map { it.temperature }?.average()?.toFloat()
            val label = runCatching { LocalDate.parse(key).format(labelFmt) }.getOrDefault(key)
            DailyMoodPoint(dateLabel = label, avgMood = avgMood, avgTemperature = avgTemp)
        }
    }

    val topFeelings = remember(windowCheckIns, windowEntries) {
        (windowCheckIns.flatMap { it.feelings } + windowEntries.flatMap { it.overallFeelings })
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(5)
            .map { it.key to it.value }
    }

    val topFactors = remember(windowCheckIns, windowEntries) {
        (windowCheckIns.flatMap { it.factors } + windowEntries.flatMap { it.factors })
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(5)
            .map { it.key to it.value }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = statusTop + if (metrics.useGenerousHeader) 28.dp else 20.dp,
                bottom = navBottom + SonderFloatingNavBottomClearance
            ),
            verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Insights",
                        style = MaterialTheme.typography.headlineLarge
                    )
                    Text(
                        text = com.example.data.model.PersonalizationFormatter.formatInsightsSubtitle(
                            userName = state.preferences.resolvedUserName
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Time Window Selector
            item {
                val windows = listOf(7 to "7 Days", 14 to "14 Days", 30 to "30 Days")
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    windows.forEachIndexed { idx, (days, label) ->
                        SegmentedButton(
                            selected = state.trendWindowDays == days,
                            onClick = { onSelectWindowDays(days) },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = windows.size),
                            label = { Text(label) }
                        )
                    }
                }
            }

            // Hybrid AI Trend Analysis & Personalized Self-Care Card
            item {
                AiTrendInsightCard(
                    state = state,
                    onAnalyze = onAnalyzeTrends,
                    onOpenCustomAiSetup = onOpenCustomAiSetup,
                    onOpenAiSettings = onOpenAiSettings,
                    onShowMessage = onShowMessage
                )
            }

            // Mood & Temperature Trajectory Chart
            item {
                SectionCard(title = "Mood & Intensity Trajectory") {
                    MoodAndTemperatureChart(points = chartPoints)
                }
            }

            // Top Feelings & Contributing Factors
            if (topFeelings.isNotEmpty()) {
                item {
                    SectionCard(title = "Most Frequent Feelings") {
                        FrequencyBarList(
                            items = topFeelings,
                            barColor = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (topFactors.isNotEmpty()) {
                item {
                    SectionCard(title = "Top Contributing Factors") {
                        FrequencyBarList(
                            items = topFactors,
                            barColor = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            // Bi-Weekly PHQ-9 & GAD-7 Assessments Hub
            item {
                SectionCard(title = "Bi-Weekly Screenings (PHQ-9 & GAD-7)") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AssessmentStatusTile(
                                type = AssessmentType.PHQ9,
                                latest = state.latestPhq9,
                                daysSince = state.daysSinceLastPhq9,
                                isDue = state.isPhq9Due,
                                onStart = { onStartAssessment(AssessmentType.PHQ9) },
                                modifier = Modifier.weight(1f)
                            )
                            AssessmentStatusTile(
                                type = AssessmentType.GAD7,
                                latest = state.latestGad7,
                                daysSince = state.daysSinceLastGad7,
                                isDue = state.isGad7Due,
                                onStart = { onStartAssessment(AssessmentType.GAD7) },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        AssessmentTrendChart(assessments = state.allAssessments)

                        if (state.preferences.screeningReminder.enabled) {
                            Text(
                                text = "Next scheduled reminder: ${state.preferences.screeningReminder.formattedNextCheckIn()} (${state.preferences.screeningReminder.frequencyDisplayLabel()}).",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Text(
                            text = "PHQ-9 and GAD-7 screenings are for personal reflection and are not medical diagnoses.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun AiTrendInsightCard(
    state: SonderUiState,
    onAnalyze: () -> Unit,
    onOpenCustomAiSetup: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onShowMessage: (String) -> Unit = {}
) {
    val aiEnabled = state.preferences.isAiEnabled
    var reportTrendTarget by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf<com.example.data.ai.AiReportFormatter.AiReportTarget?>(null)
    }
    com.example.ui.theme.SonderStyledCard(
        accented = aiEnabled,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (aiEnabled) 1f else 0.85f)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (aiEnabled) Icons.Outlined.AutoAwesome else Icons.Outlined.Block,
                    contentDescription = null,
                    tint = if (aiEnabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI Trend Analysis & Self-Care",
                        style = MaterialTheme.typography.titleLarge,
                        color = if (aiEnabled) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Text(
                        text = state.activeTrendInsightBadgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (aiEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(
                                onClickLabel = "Open AI Reflection Engine settings",
                                onClick = onOpenAiSettings
                            )
                            .testTag("insights_ai_status_link")
                    )
                }
                val currentInsight = state.trendInsight
                if (aiEnabled && currentInsight != null) {
                    IconButton(
                        onClick = {
                            val responseText = buildString {
                                appendLine("Overview: ${currentInsight.overview}")
                                if (currentInsight.emotionalPatterns.isNotEmpty()) {
                                    appendLine("\nEmotional Patterns:")
                                    currentInsight.emotionalPatterns.forEach { appendLine("- $it") }
                                }
                                if (currentInsight.factorConnections.isNotEmpty()) {
                                    appendLine("\nContributing Factors:")
                                    currentInsight.factorConnections.forEach { appendLine("- $it") }
                                }
                                if (currentInsight.assessmentNote.isNotBlank()) {
                                    appendLine("\nAssessment Note: ${currentInsight.assessmentNote}")
                                }
                                if (currentInsight.selfCareAdvice.isNotEmpty()) {
                                    appendLine("\nSelf-Care Suggestions:")
                                    currentInsight.selfCareAdvice.forEach { appendLine("- $it") }
                                }
                            }.trim()
                            reportTrendTarget = com.example.data.ai.AiReportFormatter.AiReportTarget(
                                contentType = "AI Trend Analysis",
                                engineLabel = state.activeTrendInsightBadgeText,
                                promptUsed = currentInsight.promptUsed,
                                sentContextData = currentInsight.sentContextData,
                                aiResponseText = responseText
                            )
                        },
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("insights_trend_report_flag")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.OutlinedFlag,
                            contentDescription = "Report AI trend analysis",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (!aiEnabled) {
                Text(
                    text = "This feature relies on AI to synthesize patterns and self-care suggestions. Your mood charts, check-in frequencies, and PHQ-9/GAD-7 screenings continue to work normally without AI.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("analyze_trends_button")
                ) {
                    Icon(Icons.Outlined.Block, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("AI Trend Analysis Disabled")
                }
                FilledTonalButton(
                    onClick = onOpenAiSettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("insights_enable_ai_button")
                ) {
                    Text("Enable AI in Settings")
                }
            } else {
                val insight = state.trendInsight
                if (insight == null && state.trendError == null) {
                    Text(
                        text = "Analyze your mood smileys, feelings, factors, and screenings from the last ${state.trendWindowDays} days to receive personalized self-care guidance.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (insight != null) {
                    TrendInsightContent(insight = insight)
                    Text(
                        text = androidx.compose.ui.res.stringResource(com.example.R.string.disclaimer_ai_output),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }

                reportTrendTarget?.let { target ->
                    com.example.ui.components.ReportAiContentDialog(
                        target = target,
                        onDismiss = { reportTrendTarget = null },
                        onShowMessage = onShowMessage
                    )
                }

                if (state.trendError != null) {
                    Text(
                        text = state.trendError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    if (state.trendSuggestCustomSetup) {
                        FilledTonalButton(
                            onClick = onOpenCustomAiSetup,
                            modifier = Modifier.testTag("insights_configure_custom_ai_button")
                        ) {
                            Text("Configure Custom AI Model")
                        }
                    }
                }

                Button(
                    onClick = onAnalyze,
                    enabled = !state.isAnalyzingTrends,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("analyze_trends_button")
                ) {
                    if (state.isAnalyzingTrends) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Analyzing patterns…")
                    } else {
                        Icon(Icons.Outlined.Spa, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (insight == null) {
                                "Analyze Last ${state.trendWindowDays} Days"
                            } else {
                                "Refresh Trend Analysis"
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrendInsightContent(insight: TrendInsight) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        MarkdownText(
            markdown = insight.overview,
            baseStyle = MaterialTheme.typography.bodyMedium,
            textColor = MaterialTheme.colorScheme.onSurface,
            accentColor = MaterialTheme.colorScheme.primary
        )
        if (insight.emotionalPatterns.isNotEmpty()) {
            InsightBulletSection(title = "Emotional Patterns", bullets = insight.emotionalPatterns)
        }
        if (insight.factorConnections.isNotEmpty()) {
            InsightBulletSection(title = "Contributing Factors", bullets = insight.factorConnections)
        }
        if (insight.assessmentNote.isNotBlank()) {
            com.example.ui.theme.SonderStyledSubCard(
                accented = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Outlined.Psychology,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(18.dp)
                    )
                    MarkdownText(
                        markdown = insight.assessmentNote,
                        baseStyle = MaterialTheme.typography.bodySmall,
                        textColor = MaterialTheme.colorScheme.onSurface,
                        accentColor = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        if (insight.selfCareAdvice.isNotEmpty()) {
            InsightBulletSection(title = "Personalized Self-Care", bullets = insight.selfCareAdvice)
        }
    }
}

@Composable
private fun InsightBulletSection(title: String, bullets: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        bullets.forEach { bullet ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                Text(
                    text = "•",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                MarkdownText(
                    markdown = bullet,
                    baseStyle = MaterialTheme.typography.bodySmall,
                    textColor = MaterialTheme.colorScheme.onSurface,
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun AssessmentStatusTile(
    type: AssessmentType,
    latest: WellnessAssessment?,
    daysSince: Int?,
    isDue: Boolean,
    onStart: () -> Unit,
    modifier: Modifier = Modifier
) {
    com.example.ui.theme.SonderStyledSubCard(
        accented = isDue,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = type.label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            if (latest != null) {
                Text(
                    text = "${latest.totalScore}/${type.maxScore} · ${latest.severityBand}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                val nextDays = (14 - (daysSince ?: 0)).coerceAtLeast(0)
                Text(
                    text = if (isDue) "Due now" else "Next in $nextDays days",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = "Not taken yet",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Due now",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            FilledTonalButton(
                onClick = onStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("insights_take_${type.name.lowercase()}_button")
            ) {
                Text(if (latest == null) "Begin" else "Retake")
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val metrics = com.example.ui.theme.LocalUiStyleMetrics.current
    com.example.ui.theme.SonderStyledCard(
        shape = RoundedCornerShape(metrics.cardCornerRadius),
        cornerRadiusOverride = metrics.cardCornerRadius,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleLarge)
            content()
        }
    }
}

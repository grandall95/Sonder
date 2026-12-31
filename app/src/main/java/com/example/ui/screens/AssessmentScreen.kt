package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedButton
import com.example.R
import com.example.data.model.AssessmentQuestions
import com.example.data.model.AssessmentType
import com.example.data.model.WellnessAssessment
import com.example.data.model.screeningPeriodLabel
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.LocalAppUiStyle
import com.example.ui.theme.SonderGlassBackdropHost
import com.example.ui.theme.SonderStyledCard
import com.example.ui.theme.SonderStyledSubCard
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssessmentScreen(
    type: AssessmentType,
    previousAssessment: WellnessAssessment?,
    onSubmit: (answers: List<Int>, difficultyAnswer: Int?, onSaved: (WellnessAssessment) -> Unit) -> Unit,
    onOpenResources: () -> Unit,
    onDone: () -> Unit
) {
    val overlayHandlesBack = com.example.ui.components.LocalOverlayHandlesBack.current
    if (!overlayHandlesBack) {
        BackHandler(onBack = onDone)
    }

    val questions = remember(type) { AssessmentQuestions.itemsFor(type) }
    val answers = remember(type) {
        mutableStateListOf<Int?>().apply { repeat(questions.size) { add(null) } }
    }
    var difficultyAnswer by remember { mutableStateOf<Int?>(null) }
    var completedResult by remember { mutableStateOf<WellnessAssessment?>(null) }

    val answeredCount = answers.count { it != null }
    val allAnswered = answeredCount == questions.size

    val isGlass = LocalAppUiStyle.current.isGlassStyle

    SonderGlassBackdropHost(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = if (isGlass) Color.Transparent else MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("${type.label} Screening", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = type.fullName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onDone, modifier = Modifier.testTag("assessment_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Go back")
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onOpenResources,
                            modifier = Modifier.testTag("assessment_open_resources_icon")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FavoriteBorder,
                                contentDescription = "Open Support and Crisis Resources",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = if (isGlass) Color.Transparent else MaterialTheme.colorScheme.background,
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
                .padding(top = innerPadding.calculateTopPadding()),
            contentAlignment = Alignment.TopCenter
        ) {
            val result = completedResult
            if (result != null) {
                AssessmentResultView(
                    assessment = result,
                    previous = previousAssessment,
                    navBottomPadding = navBottom,
                    onOpenResources = onOpenResources,
                    onDone = onDone
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 14.dp,
                        bottom = navBottom + 20.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Progress",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "$answeredCount of ${questions.size} answered",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { answeredCount.toFloat() / questions.size.toFloat() },
                                modifier = Modifier.fillMaxWidth()
                            )
                            SonderStyledSubCard(modifier = Modifier.fillMaxWidth()) {
                                val today = remember { LocalDate.now() }
                                val periodText = remember(today) {
                                    val fmt = DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.getDefault())
                                    "${today.minusDays(14).format(fmt)} to ${today.format(fmt)}"
                                }
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = AssessmentQuestions.phq9PromptHeader,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = "Reflection Period: $periodText",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    itemsIndexed(questions) { index, questionText ->
                        QuestionCard(
                            number = index + 1,
                            question = questionText,
                            options = AssessmentQuestions.scaleOptions,
                            selectedValue = answers[index],
                            onSelect = { answers[index] = it }
                        )
                    }

                    item {
                        QuestionCard(
                            number = questions.size + 1,
                            question = AssessmentQuestions.difficultyQuestion,
                            options = AssessmentQuestions.difficultyOptions,
                            selectedValue = difficultyAnswer,
                            onSelect = { difficultyAnswer = it },
                            optionalLabel = "Optional"
                        )
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = stringResource(R.string.disclaimer_non_diagnostic),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    if (allAnswered) {
                                        onSubmit(answers.map { it ?: 0 }, difficultyAnswer) { saved ->
                                            completedResult = saved
                                        }
                                    }
                                },
                                enabled = allAnswered,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("submit_assessment_button")
                            ) {
                                Text(
                                    if (allAnswered) {
                                        "Complete ${type.label}"
                                    } else {
                                        "Answer all ${questions.size} questions to finish"
                                    }
                                )
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(24.dp)) }
                }
            }
        }
    }
    }
}

@Composable
private fun QuestionCard(
    number: Int,
    question: String,
    options: List<Pair<Int, String>>,
    selectedValue: Int?,
    onSelect: (Int) -> Unit,
    optionalLabel: String? = null
) {
    SonderStyledCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Question $number",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                if (optionalLabel != null) {
                    Text(
                        text = optionalLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = question,
                style = MaterialTheme.typography.titleSmall
            )
            options.forEach { (value, label) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(value) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selectedValue == value,
                        onClick = { onSelect(value) }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "$label ($value)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun AssessmentResultView(
    assessment: WellnessAssessment,
    previous: WellnessAssessment?,
    navBottomPadding: androidx.compose.ui.unit.Dp,
    onOpenResources: () -> Unit,
    onDone: () -> Unit
) {
    val showSupport = AssessmentQuestions.shouldShowSupportResources(
        assessment.type,
        assessment.answers,
        assessment.totalScore
    )
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 20.dp,
            bottom = navBottomPadding + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SonderStyledCard(
                accented = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("assessment_result_card")
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = "${assessment.type.label} Saved",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${assessment.totalScore} / ${assessment.type.maxScore}",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${assessment.severityBand} Range",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (previous != null) {
                        val delta = assessment.totalScore - previous.totalScore
                        val deltaText = when {
                            delta < 0 -> "${-delta} points lower than your previous check-in (${previous.totalScore})"
                            delta > 0 -> "+$delta points higher than your previous check-in (${previous.totalScore})"
                            else -> "Unchanged from your previous check-in (${previous.totalScore})"
                        }
                        Text(
                            text = deltaText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "14-Day Period Covered: ${assessment.screeningPeriodLabel()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Recommended next check-in: 14 days from today.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (showSupport) {
            item {
                SonderStyledCard(
                    accented = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("crisis_support_card")
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FavoriteBorder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "You don't have to carry this alone",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "Your responses suggest things have felt especially heavy recently. Reaching out to a trusted friend, healthcare professional, or counselor can really help.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "• US & Canada: Call or text 988 (Suicide & Crisis Lifeline, free & confidential 24/7)\n• Crisis Text Line: Text HOME to 741741\n• Outside the US: Contact your local emergency services or visit findahelpline.com",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                        FilledTonalButton(
                            onClick = onOpenResources,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("assessment_crisis_resources_button")
                        ) {
                            Icon(Icons.Outlined.FavoriteBorder, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open Support & Crisis Resources")
                        }
                    }
                }
            }
        }

        if (!showSupport) {
            item {
                OutlinedButton(
                    onClick = onOpenResources,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("assessment_support_resources_button")
                ) {
                    Icon(Icons.Outlined.FavoriteBorder, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Support & Crisis Resources")
                }
            }
        }

        item {
            SonderStyledSubCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.disclaimer_non_diagnostic),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Button(
                onClick = onDone,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("assessment_done_button")
            ) {
                Text("Return to Insights")
            }
        }
    }
}

package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.data.local.AffectSuggestionMapper
import com.example.data.model.CustomItem
import com.example.data.model.FeelingItem
import com.example.data.model.MoodSmiley
import com.example.ui.SonderUiState
import com.example.ui.components.AddCustomItemDialog
import com.example.ui.components.DeleteCustomItemConfirmDialog
import com.example.ui.components.FeelingsPickerSheet
import androidx.compose.ui.graphics.Color
import com.example.ui.components.FiveSmileySelector
import com.example.ui.theme.LocalAppUiStyle
import com.example.ui.theme.SonderGlassBackdropHost
import com.example.ui.theme.SonderStyledCard
import com.example.ui.theme.SonderStyledSubCard
import kotlin.math.roundToInt

enum class CheckInMode {
    TEMPERATURE_CHECK,
    END_OF_DAY
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalLayoutApi::class,
    ExperimentalFoundationApi::class
)
@Composable
fun CheckInScreen(
    mode: CheckInMode,
    state: SonderUiState,
    quickPickFeelings: List<FeelingItem>,
    onAddCustomFeeling: (name: String, definition: String) -> Unit,
    onUpdateCustomFeeling: ((id: String, name: String, definition: String) -> Unit)? = null,
    onDeleteCustomFeeling: ((id: String) -> Unit)? = null,
    onAddCustomFactor: (name: String, definition: String) -> Unit,
    onUpdateCustomFactor: ((id: String, name: String, definition: String) -> Unit)? = null,
    onDeleteCustomFactor: ((id: String) -> Unit)? = null,
    onSaveTemperatureCheck: (moodLevel: Int, temp: Int, feelings: List<String>, factors: List<String>, note: String) -> Unit,
    onSaveEndOfDay: (moodLevel: Int, feelings: List<String>, factors: List<String>, note: String, segueToJournal: Boolean) -> Unit,
    enableBackHandler: Boolean = true,
    onBack: () -> Unit
) {
    val overlayHandlesBack = com.example.ui.components.LocalOverlayHandlesBack.current
    if (enableBackHandler && !overlayHandlesBack) {
        BackHandler(onBack = onBack)
    }

    val haptics = LocalHapticFeedback.current
    val existingEod = if (mode == CheckInMode.END_OF_DAY) state.todayDailyEntry else null
    val todayAggregatedFeelings = remember(state.todayCheckIns) {
        state.todayCheckIns.flatMap { it.feelings }.distinct()
    }
    val todayAggregatedFactors = remember(state.todayCheckIns) {
        state.todayCheckIns.flatMap { it.factors }.distinct()
    }
    val defaultMood = remember(mode, existingEod, state.todayCheckIns) {
        when {
            existingEod != null -> existingEod.overallMoodLevel
            mode == CheckInMode.END_OF_DAY && state.todayCheckIns.isNotEmpty() ->
                state.todayCheckIns.map { it.moodLevel }.average().roundToInt().coerceIn(1, 5)
            else -> 3
        }
    }
    val inferredEodTemp = remember(state.todayCheckIns) {
        if (state.todayCheckIns.isNotEmpty()) {
            state.todayCheckIns.map { it.temperature }.average().roundToInt().coerceIn(1, 10)
        } else 5
    }

    var moodLevel by remember { mutableIntStateOf(defaultMood) }
    var temperature by remember { mutableFloatStateOf(5f) }
    var shuffleOffset by remember { mutableIntStateOf(0) }
    var selectedFeelings by remember {
        mutableStateOf(
            when {
                existingEod != null -> existingEod.overallFeelings
                mode == CheckInMode.END_OF_DAY -> todayAggregatedFeelings.take(6)
                else -> emptyList()
            }
        )
    }
    var selectedFactors by remember {
        mutableStateOf(
            when {
                existingEod != null -> existingEod.factors
                mode == CheckInMode.END_OF_DAY -> todayAggregatedFactors.take(6)
                else -> emptyList()
            }
        )
    }
    var note by remember { mutableStateOf(existingEod?.reflectionNote.orEmpty()) }
    var showFeelingsPicker by remember { mutableStateOf(false) }
    var showCustomFactorDialog by remember { mutableStateOf(false) }
    var showManageCustomFactorsDialog by remember { mutableStateOf(false) }
    var editingCustomFactor by remember { mutableStateOf<CustomItem?>(null) }
    var deletingCustomFactor by remember { mutableStateOf<CustomItem?>(null) }
    val customFactorsByLowerName = remember(state.customFactors) {
        state.customFactors.associateBy { it.name.lowercase() }
    }

    val effectiveTemperature = if (mode == CheckInMode.TEMPERATURE_CHECK) {
        temperature.roundToInt()
    } else {
        inferredEodTemp
    }

    val dynamicSuggestions = remember(moodLevel, effectiveTemperature, state.allFeelingsCatalog, shuffleOffset) {
        AffectSuggestionMapper.suggest(
            moodLevel = moodLevel,
            temperature = effectiveTemperature,
            allFeelings = state.allFeelingsCatalog,
            shuffleOffset = shuffleOffset
        )
    }

    fun toggleFeeling(name: String) {
        selectedFeelings = if (selectedFeelings.any { it.equals(name, ignoreCase = true) }) {
            selectedFeelings.filterNot { it.equals(name, ignoreCase = true) }
        } else {
            selectedFeelings + name
        }
    }

    fun toggleFactor(name: String) {
        selectedFactors = if (selectedFactors.any { it.equals(name, ignoreCase = true) }) {
            selectedFactors.filterNot { it.equals(name, ignoreCase = true) }
        } else {
            selectedFactors + name
        }
    }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val noteBringIntoView = remember { BringIntoViewRequester() }
    var isNoteFocused by remember { mutableStateOf(false) }
    val imeVisible = WindowInsets.isImeVisible

    LaunchedEffect(isNoteFocused, imeVisible, note) {
        if (isNoteFocused && imeVisible) {
            delay(120)
            noteBringIntoView.bringIntoView()
        }
    }

    val isGlass = LocalAppUiStyle.current.isGlassStyle

    SonderGlassBackdropHost(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = if (isGlass) Color.Transparent else MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = if (mode == CheckInMode.TEMPERATURE_CHECK) {
                                "Temperature Check"
                            } else {
                                "End-of-Day Check-In"
                            },
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("checkin_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Go back")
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
                    top = 12.dp,
                    bottom = navBottom + 20.dp
                ),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // End-of-Day recap banner showing today's temperature checks
                if (mode == CheckInMode.END_OF_DAY && state.todayCheckIns.isNotEmpty()) {
                    item {
                        SonderStyledCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Today's Snapshot (${state.todayCheckIns.size} temperature checks)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                val avgMood = state.todayCheckIns.map { it.moodLevel }.average()
                                val avgTemp = state.todayCheckIns.map { it.temperature }.average()
                                Text(
                                    text = "Average mood %.1f/5 · Average intensity %.1f/10".format(avgMood, avgTemp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (todayAggregatedFeelings.isNotEmpty()) {
                                    Text(
                                        text = "Feelings logged earlier: ${todayAggregatedFeelings.take(8).joinToString(", ")}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                // 1. Five Minimalist Smiley Faces
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = if (mode == CheckInMode.TEMPERATURE_CHECK) {
                                "How do you feel right now?"
                            } else {
                                "How did today feel overall?"
                            },
                            style = MaterialTheme.typography.headlineSmall
                        )
                        FiveSmileySelector(
                            selectedLevel = moodLevel,
                            onSelect = {
                                moodLevel = it
                                shuffleOffset = 0
                            }
                        )
                        Text(
                            text = MoodSmiley.fromLevel(moodLevel).shortHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // 2. Emotional Temperature / Intensity Gauge (for Temperature Check)
                if (mode == CheckInMode.TEMPERATURE_CHECK) {
                    item {
                        SonderStyledCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val tempInt = temperature.roundToInt()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Emotional Temperature",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "$tempInt / 10",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = temperature,
                                    onValueChange = { temperature = it },
                                    valueRange = 1f..10f,
                                    steps = 8,
                                    modifier = Modifier.testTag("temperature_slider")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "1 · Quiet / Mild",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "10 · Intense / Vivid",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Dynamically Matched Feelings + Mixed Feelings (before Browse 850+)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Feelings & Emotions",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = "Suggested for ${dynamicSuggestions.contextLabel}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = { shuffleOffset++ },
                                    modifier = Modifier.testTag("shuffle_feelings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Shuffle,
                                        contentDescription = "Show more feelings for this mood",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(
                                    onClick = { showFeelingsPicker = true },
                                    modifier = Modifier.testTag("open_feelings_picker_button")
                                ) {
                                    Text("Browse 850+")
                                }
                            }
                        }

                        if (selectedFeelings.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                itemVerticalAlignment = Alignment.CenterVertically
                            ) {
                                selectedFeelings.forEach { feeling ->
                                    InputChip(
                                        selected = true,
                                        onClick = { toggleFeeling(feeling) },
                                        shape = CircleShape,
                                        label = { Text(feeling, maxLines = 1) },
                                        trailingIcon = {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = "Remove $feeling",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        val unselectedRecentFeelings = remember(state.recentFeelings, selectedFeelings) {
                            state.recentFeelings.filterNot { recent ->
                                selectedFeelings.any { it.equals(recent, ignoreCase = true) }
                            }
                        }
                        if (unselectedRecentFeelings.isNotEmpty()) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.testTag("recent_feelings_section")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.History,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Recent",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    itemVerticalAlignment = Alignment.CenterVertically
                                ) {
                                    unselectedRecentFeelings.forEach { feeling ->
                                        FilterChip(
                                            selected = false,
                                            onClick = { toggleFeeling(feeling) },
                                            shape = CircleShape,
                                            label = { Text(feeling, maxLines = 1) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                                                labelColor = MaterialTheme.colorScheme.onSurface
                                            ),
                                            border = FilterChipDefaults.filterChipBorder(
                                                enabled = true,
                                                selected = false,
                                                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                                            ),
                                            modifier = Modifier.testTag("recent_feeling_chip_${feeling.lowercase().replace(" ", "_")}")
                                        )
                                    }
                                }
                            }
                        }

                        AnimatedContent(
                            targetState = dynamicSuggestions,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "dynamic_feelings_transition"
                        ) { suggestions ->
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    itemVerticalAlignment = Alignment.CenterVertically
                                ) {
                                    suggestions.matchedFeelings.forEach { item ->
                                        val isSelected = selectedFeelings.any { it.equals(item.name, ignoreCase = true) }
                                        if (!isSelected) {
                                            FilterChip(
                                                selected = false,
                                                onClick = { toggleFeeling(item.name) },
                                                shape = CircleShape,
                                                label = { Text(item.name, maxLines = 1) }
                                            )
                                        }
                                    }
                                }

                                val unselectedMixed = suggestions.mixedFeelings.filterNot { item ->
                                    selectedFeelings.any { it.equals(item.name, ignoreCase = true) }
                                }
                                if (unselectedMixed.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "Also feeling something mixed?",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            itemVerticalAlignment = Alignment.CenterVertically
                                        ) {
                                            unselectedMixed.forEach { item ->
                                                FilterChip(
                                                    selected = false,
                                                    onClick = { toggleFeeling(item.name) },
                                                    shape = CircleShape,
                                                    label = { Text(item.name, maxLines = 1) },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.28f),
                                                        labelColor = MaterialTheme.colorScheme.onSurface
                                                    ),
                                                    border = FilterChipDefaults.filterChipBorder(
                                                        enabled = true,
                                                        selected = false,
                                                        borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Contributing Factors (Standard + Custom)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Contributing Factors",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = "What's influencing how you feel?",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (state.customFactors.isNotEmpty() && (onUpdateCustomFactor != null || onDeleteCustomFactor != null)) {
                                    IconButton(
                                        onClick = { showManageCustomFactorsDialog = true },
                                        modifier = Modifier.testTag("manage_custom_factors_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = "Edit or delete custom factors",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = { showCustomFactorDialog = true },
                                    modifier = Modifier.testTag("add_custom_factor_button")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Custom")
                                }
                            }
                        }

                        if (state.recentFactors.isNotEmpty()) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.testTag("recent_factors_section")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.History,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Recent",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    itemVerticalAlignment = Alignment.CenterVertically
                                ) {
                                    state.recentFactors.forEach { factor ->
                                        val isSelected = selectedFactors.any { it.equals(factor, ignoreCase = true) }
                                        val customItem = customFactorsByLowerName[factor.lowercase()]
                                        if (customItem != null && (onUpdateCustomFactor != null || onDeleteCustomFactor != null)) {
                                            Box(
                                                modifier = Modifier.minimumInteractiveComponentSize(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (isSelected) {
                                                        MaterialTheme.colorScheme.secondaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                                                    },
                                                    contentColor = if (isSelected) {
                                                        MaterialTheme.colorScheme.onSecondaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    },
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (isSelected) MaterialTheme.colorScheme.primary
                                                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                                                    ),
                                                    modifier = Modifier
                                                        .heightIn(min = 32.dp)
                                                        .clip(CircleShape)
                                                        .combinedClickable(
                                                            onClick = { toggleFactor(factor) },
                                                            onLongClick = {
                                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                editingCustomFactor = customItem
                                                            }
                                                        )
                                                        .testTag("recent_factor_chip_${factor.lowercase().replace(" ", "_")}")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        if (isSelected) {
                                                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        }
                                                        Text(factor, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                                    }
                                                }
                                            }
                                        } else {
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = { toggleFactor(factor) },
                                                shape = CircleShape,
                                                label = { Text(factor, maxLines = 1) },
                                                leadingIcon = if (isSelected) {
                                                    {
                                                        Icon(
                                                            Icons.Default.Check,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                } else null,
                                                colors = FilterChipDefaults.filterChipColors(
                                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                                                    labelColor = MaterialTheme.colorScheme.onSurface
                                                ),
                                                border = FilterChipDefaults.filterChipBorder(
                                                    enabled = true,
                                                    selected = isSelected,
                                                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                                                ),
                                                modifier = Modifier.testTag("recent_factor_chip_${factor.lowercase().replace(" ", "_")}")
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = "All Factors",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        val nonRecentFactors = remember(state.allContributingFactors, state.recentFactors) {
                            if (state.recentFactors.isEmpty()) {
                                state.allContributingFactors
                            } else {
                                state.allContributingFactors.filterNot { f ->
                                    state.recentFactors.any { it.equals(f, ignoreCase = true) }
                                }
                            }
                        }

                        if (nonRecentFactors.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                itemVerticalAlignment = Alignment.CenterVertically
                            ) {
                                nonRecentFactors.forEach { factor ->
                                    val isSelected = selectedFactors.any { it.equals(factor, ignoreCase = true) }
                                    val customItem = customFactorsByLowerName[factor.lowercase()]
                                    if (customItem != null && (onUpdateCustomFactor != null || onDeleteCustomFactor != null)) {
                                        Box(
                                            modifier = Modifier.minimumInteractiveComponentSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.secondaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.surface
                                                },
                                                contentColor = if (isSelected) {
                                                    MaterialTheme.colorScheme.onSecondaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isSelected) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.outlineVariant
                                                ),
                                                modifier = Modifier
                                                    .heightIn(min = 32.dp)
                                                    .clip(CircleShape)
                                                    .combinedClickable(
                                                        onClick = { toggleFactor(factor) },
                                                        onLongClick = {
                                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            editingCustomFactor = customItem
                                                        }
                                                    )
                                                    .testTag("custom_factor_chip_${factor.lowercase().replace(" ", "_")}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    if (isSelected) {
                                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    }
                                                    Text(factor, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                                }
                                            }
                                        }
                                    } else {
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { toggleFactor(factor) },
                                            shape = CircleShape,
                                            label = { Text(factor, maxLines = 1) },
                                            leadingIcon = if (isSelected) {
                                                {
                                                    Icon(
                                                        Icons.Default.Check,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            } else null
                                        )
                                    }
                                }
                            }
                            if (state.customFactors.isNotEmpty() && (onUpdateCustomFactor != null || onDeleteCustomFactor != null)) {
                                Text(
                                    text = "Tip: Long-press any custom factor chip (or tap the edit icon) to edit or delete it.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // 5. Optional Note (auto-scrolls above keyboard when focused or typing)
                item(key = "checkin_optional_note") {
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = {
                            Text(
                                if (mode == CheckInMode.TEMPERATURE_CHECK) {
                                    "Quick note about this moment (optional)"
                                } else {
                                    "Anything on your mind from today? (optional)"
                                }
                            )
                        },
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewRequester(noteBringIntoView)
                            .onFocusEvent { focusState ->
                                isNoteFocused = focusState.isFocused
                                if (focusState.isFocused) {
                                    coroutineScope.launch {
                                        delay(220)
                                        noteBringIntoView.bringIntoView()
                                    }
                                }
                            }
                            .testTag("checkin_note_input")
                    )
                }

                // 6. Save Actions
                item {
                    if (mode == CheckInMode.TEMPERATURE_CHECK) {
                        Button(
                            onClick = {
                                onSaveTemperatureCheck(
                                    moodLevel,
                                    temperature.roundToInt(),
                                    selectedFeelings,
                                    selectedFactors,
                                    note
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("save_temperature_check_button")
                        ) {
                            Text("Save Temperature Check")
                        }
                    } else {
                        val aiEnabled = state.preferences.isAiEnabled
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (aiEnabled) {
                                Button(
                                    onClick = {
                                        onSaveEndOfDay(
                                            moodLevel,
                                            selectedFeelings,
                                            selectedFactors,
                                            note,
                                            true
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("save_eod_reflect_ai_button")
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Save & Reflect with AI")
                                }
                                OutlinedButton(
                                    onClick = {
                                        onSaveEndOfDay(
                                            moodLevel,
                                            selectedFeelings,
                                            selectedFactors,
                                            note,
                                            false
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("save_eod_only_button")
                                ) {
                                    Text("Save Check-In Only")
                                }
                            } else {
                                Button(
                                    onClick = {
                                        onSaveEndOfDay(
                                            moodLevel,
                                            selectedFeelings,
                                            selectedFactors,
                                            note,
                                            false
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("save_eod_only_button")
                                ) {
                                    Text("Save Check-In")
                                }
                                OutlinedButton(
                                    onClick = {},
                                    enabled = false,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .alpha(0.55f)
                                        .testTag("save_eod_reflect_ai_button")
                                ) {
                                    Icon(Icons.Outlined.Block, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Save & Reflect with AI (AI Off)")
                                }
                                Text(
                                    text = "AI features are currently turned off in Settings. Re-enable AI to launch guided reflection automatically.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }

    if (showFeelingsPicker) {
        FeelingsPickerSheet(
            allFeelings = state.allFeelingsCatalog,
            quickPicks = quickPickFeelings,
            selectedFeelings = selectedFeelings,
            onToggleFeeling = ::toggleFeeling,
            onAddCustomFeeling = { name, def ->
                onAddCustomFeeling(name, def)
                if (selectedFeelings.none { it.equals(name, ignoreCase = true) }) {
                    selectedFeelings = selectedFeelings + name
                }
            },
            onUpdateCustomFeeling = onUpdateCustomFeeling,
            onDeleteCustomFeeling = onDeleteCustomFeeling,
            onDismiss = { showFeelingsPicker = false }
        )
    }

    if (showCustomFactorDialog) {
        AddCustomItemDialog(
            title = "Add Contributing Factor",
            nameLabel = "Factor name (e.g., Travel, Therapy, Reading)",
            definitionLabel = "Short note (optional)",
            onConfirm = { name, def ->
                onAddCustomFactor(name, def)
                if (selectedFactors.none { it.equals(name, ignoreCase = true) }) {
                    selectedFactors = selectedFactors + name
                }
                showCustomFactorDialog = false
            },
            onDismiss = { showCustomFactorDialog = false }
        )
    }

    if (showManageCustomFactorsDialog) {
        AlertDialog(
            onDismissRequest = { showManageCustomFactorsDialog = false },
            title = { Text("Custom Factors", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.customFactors.isEmpty()) {
                        Text(
                            text = "No custom factors added yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        state.customFactors.forEach { item ->
                            SonderStyledSubCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(start = 12.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Medium
                                        )
                                        if (item.definition.isNotBlank()) {
                                            Text(
                                                text = item.definition,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (onUpdateCustomFactor != null) {
                                        IconButton(onClick = {
                                            showManageCustomFactorsDialog = false
                                            editingCustomFactor = item
                                        }) {
                                            Icon(
                                                Icons.Outlined.Edit,
                                                contentDescription = "Edit ${item.name}",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    if (onDeleteCustomFactor != null) {
                                        IconButton(onClick = {
                                            showManageCustomFactorsDialog = false
                                            deletingCustomFactor = item
                                        }) {
                                            Icon(
                                                Icons.Outlined.DeleteOutline,
                                                contentDescription = "Delete ${item.name}",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Text(
                        text = "Past check-ins and daily entries keep their original logged labels.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showManageCustomFactorsDialog = false }) {
                    Text("Done")
                }
            }
        )
    }

    editingCustomFactor?.let { factorItem ->
        AddCustomItemDialog(
            title = "Edit Custom Factor",
            nameLabel = "Factor name",
            definitionLabel = "Short note (optional)",
            initialName = factorItem.name,
            initialDefinition = factorItem.definition,
            confirmLabel = "Save",
            noteText = "Past check-ins and daily entries keep their original logged labels.",
            onConfirm = { name, def ->
                onUpdateCustomFactor?.invoke(factorItem.id, name, def)
                editingCustomFactor = null
            },
            onDismiss = { editingCustomFactor = null }
        )
    }

    deletingCustomFactor?.let { factorItem ->
        DeleteCustomItemConfirmDialog(
            itemName = factorItem.name,
            itemLabel = "factor",
            onConfirm = {
                onDeleteCustomFactor?.invoke(factorItem.id)
                deletingCustomFactor = null
            },
            onDismiss = { deletingCustomFactor = null }
        )
    }
    }
}

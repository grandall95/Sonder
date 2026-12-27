package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.FeelingItem

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FeelingsPickerSheet(
    allFeelings: List<FeelingItem>,
    quickPicks: List<FeelingItem>,
    selectedFeelings: List<String>,
    onToggleFeeling: (String) -> Unit,
    onAddCustomFeeling: (name: String, definition: String) -> Unit,
    onUpdateCustomFeeling: ((id: String, name: String, definition: String) -> Unit)? = null,
    onDeleteCustomFeeling: ((id: String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Quick Picks, 1 = All A-Z, 2 = Custom
    var selectedLetter by remember { mutableStateOf<Char?>(null) }
    var inspectedFeeling by remember { mutableStateOf<FeelingItem?>(null) }
    var showAddCustomDialog by remember { mutableStateOf(false) }
    var editingFeeling by remember { mutableStateOf<FeelingItem?>(null) }
    var deletingFeeling by remember { mutableStateOf<FeelingItem?>(null) }

    val customFeelings = remember(allFeelings) {
        allFeelings.filter { it.isCustom }
    }

    val availableLetters = remember(allFeelings) {
        allFeelings.mapNotNull { it.name.firstOrNull()?.uppercaseChar() }
            .filter { it in 'A'..'Z' }
            .distinct()
            .sorted()
    }

    val filteredFeelings by remember(searchQuery, activeTab, selectedLetter, allFeelings, quickPicks, customFeelings) {
        derivedStateOf {
            val q = searchQuery.trim()
            if (q.isNotEmpty()) {
                allFeelings.filter {
                    it.name.contains(q, ignoreCase = true) ||
                        it.definition.contains(q, ignoreCase = true) ||
                        it.origin.contains(q, ignoreCase = true)
                }
            } else {
                when (activeTab) {
                    0 -> quickPicks
                    1 -> if (selectedLetter != null) {
                        allFeelings.filter {
                            it.name.firstOrNull()?.uppercaseChar() == selectedLetter
                        }
                    } else {
                        allFeelings
                    }
                    else -> customFeelings
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.90f)
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Feelings & Emotions",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Pick as many as fit (${allFeelings.size} feelings + custom)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("feelings_picker_done_button")
                ) {
                    Text(if (selectedFeelings.isEmpty()) "Done" else "Done (${selectedFeelings.size})")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("feelings_search_input"),
                placeholder = { Text("Search 850+ feelings, origins, or definitions…") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search feelings") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )

            // Selected pills tray
            if (selectedFeelings.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(selectedFeelings, key = { it }) { feeling ->
                        InputChip(
                            selected = true,
                            onClick = { onToggleFeeling(feeling) },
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

            Spacer(modifier = Modifier.height(12.dp))

            // Mode switcher when not actively searching
            if (searchQuery.isBlank()) {
                val tabs = listOf("Quick Picks", "All A–Z", "Custom (${customFeelings.size})")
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
                        tabs.forEachIndexed { idx, label ->
                            val isSelected = activeTab == idx
                            Surface(
                                shape = CircleShape,
                                color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                                contentColor = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .heightIn(min = 42.dp)
                                    .clickable { activeTab = idx }
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // A-Z jump strip for All A-Z tab
            if (searchQuery.isBlank() && activeTab == 1) {
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = selectedLetter == null,
                            onClick = { selectedLetter = null },
                            shape = CircleShape,
                            label = { Text("All") }
                        )
                    }
                    items(availableLetters) { letter ->
                        FilterChip(
                            selected = selectedLetter == letter,
                            onClick = { selectedLetter = if (selectedLetter == letter) null else letter },
                            shape = CircleShape,
                            label = { Text(letter.toString()) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Add Custom Feeling action row
            OutlinedButton(
                onClick = { showAddCustomDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_custom_feeling_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (searchQuery.isNotBlank()) {
                        "Add \"${searchQuery.trim()}\" as custom feeling"
                    } else {
                        "Create custom feeling or mood"
                    }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (filteredFeelings.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (activeTab == 2 && searchQuery.isBlank()) {
                            "No custom feelings yet"
                        } else {
                            "No matching feelings found"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Human emotions are nuanced—add any custom feeling above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (searchQuery.isBlank() && activeTab == 0) {
                // Quick Picks view as inviting flow chips with long-press/info access
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text(
                            text = "Tap to select multiple · Tap the info icon in A–Z to read full definitions",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    item {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            filteredFeelings.forEach { item ->
                                val isSelected = selectedFeelings.any { it.equals(item.name, ignoreCase = true) }
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onToggleFeeling(item.name) },
                                    shape = CircleShape,
                                    label = { Text(item.name, maxLines = 1) },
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
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredFeelings, key = { "${it.isCustom}_${it.name}" }) { item ->
                        val isSelected = selectedFeelings.any { it.equals(item.name, ignoreCase = true) }
                        FeelingRowCard(
                            item = item,
                            isSelected = isSelected,
                            onToggle = { onToggleFeeling(item.name) },
                            onInspect = { inspectedFeeling = item },
                            onEdit = if (item.isCustom && item.customItemId != null && onUpdateCustomFeeling != null) {
                                { editingFeeling = item }
                            } else null,
                            onDelete = if (item.isCustom && item.customItemId != null && onDeleteCustomFeeling != null) {
                                { deletingFeeling = item }
                            } else null
                        )
                    }
                }
            }
        }
    }

    inspectedFeeling?.let { feeling ->
        val canManage = feeling.isCustom && feeling.customItemId != null
        AlertDialog(
            onDismissRequest = { inspectedFeeling = null },
            title = {
                Column {
                    Text(feeling.name, style = MaterialTheme.typography.headlineSmall)
                    if (feeling.origin.isNotBlank()) {
                        Text(
                            text = "Origin: ${feeling.origin}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else if (feeling.isCustom) {
                        Text(
                            text = "Custom feeling",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = feeling.definition.ifBlank { "Custom personal feeling added by you." },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (canManage && (onUpdateCustomFeeling != null || onDeleteCustomFeeling != null)) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (onUpdateCustomFeeling != null) {
                                OutlinedButton(onClick = {
                                    inspectedFeeling = null
                                    editingFeeling = feeling
                                }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Edit")
                                }
                            }
                            if (onDeleteCustomFeeling != null) {
                                TextButton(onClick = {
                                    inspectedFeeling = null
                                    deletingFeeling = feeling
                                }) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Delete", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                val isSelected = selectedFeelings.any { it.equals(feeling.name, ignoreCase = true) }
                Button(onClick = {
                    onToggleFeeling(feeling.name)
                    inspectedFeeling = null
                }) {
                    Text(if (isSelected) "Remove" else "Select Feeling")
                }
            },
            dismissButton = {
                TextButton(onClick = { inspectedFeeling = null }) {
                    Text("Close")
                }
            }
        )
    }

    if (showAddCustomDialog) {
        AddCustomItemDialog(
            title = "Add Custom Feeling",
            nameLabel = "Feeling or mood name",
            definitionLabel = "What does it feel like to you? (optional)",
            initialName = searchQuery.trim(),
            onConfirm = { name, def ->
                onAddCustomFeeling(name, def)
                showAddCustomDialog = false
                searchQuery = ""
            },
            onDismiss = { showAddCustomDialog = false }
        )
    }

    editingFeeling?.let { feeling ->
        val id = feeling.customItemId
        if (id != null && onUpdateCustomFeeling != null) {
            AddCustomItemDialog(
                title = "Edit Custom Feeling",
                nameLabel = "Feeling or mood name",
                definitionLabel = "What does it feel like to you? (optional)",
                initialName = feeling.name,
                initialDefinition = feeling.definition,
                confirmLabel = "Save",
                noteText = "Past check-ins and daily entries keep their original logged labels.",
                onConfirm = { name, def ->
                    onUpdateCustomFeeling(id, name, def)
                    editingFeeling = null
                },
                onDismiss = { editingFeeling = null }
            )
        } else {
            editingFeeling = null
        }
    }

    deletingFeeling?.let { feeling ->
        val id = feeling.customItemId
        if (id != null && onDeleteCustomFeeling != null) {
            DeleteCustomItemConfirmDialog(
                itemName = feeling.name,
                itemLabel = "feeling",
                onConfirm = {
                    onDeleteCustomFeeling(id)
                    deletingFeeling = null
                },
                onDismiss = { deletingFeeling = null }
            )
        } else {
            deletingFeeling = null
        }
    }
}

@Composable
private fun FeelingRowCard(
    item: FeelingItem,
    isSelected: Boolean,
    onToggle: () -> Unit,
    onInspect: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (item.origin.isNotBlank()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "· ${item.origin}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (item.isCustom) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "· Custom",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                if (item.definition.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.definition,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (isSelected) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
            }
            if (onEdit != null) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_feeling_${item.name.lowercase().replace(" ", "_")}")
                ) {
                    Icon(
                        Icons.Outlined.Edit,
                        contentDescription = "Edit ${item.name}",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            if (onDelete != null) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_feeling_${item.name.lowercase().replace(" ", "_")}")
                ) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete ${item.name}",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            IconButton(
                onClick = onInspect
            ) {
                Icon(
                    Icons.Outlined.Info,
                    contentDescription = "Read definition of ${item.name}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
fun AddCustomItemDialog(
    title: String,
    nameLabel: String,
    definitionLabel: String,
    initialName: String = "",
    initialDefinition: String = "",
    confirmLabel: String = "Add",
    noteText: String? = null,
    onConfirm: (name: String, definition: String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var definition by remember(initialDefinition) { mutableStateOf(initialDefinition) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(nameLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_item_name_input")
                )
                OutlinedTextField(
                    value = definition,
                    onValueChange = { definition = it },
                    label = { Text(definitionLabel) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!noteText.isNullOrBlank()) {
                    Text(
                        text = noteText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onConfirm(name.trim(), definition.trim()) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("custom_item_save_button")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun DeleteCustomItemConfirmDialog(
    itemName: String,
    itemLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Delete \"$itemName\"?",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Text(
                text = "This removes the custom $itemLabel from your picker catalog. Past check-ins and daily entries will keep their original labels.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.testTag("confirm_delete_custom_item_button")
            ) {
                Text("Delete")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

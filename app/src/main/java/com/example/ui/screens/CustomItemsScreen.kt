package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CustomItem
import com.example.data.model.CustomItemType
import com.example.ui.SonderUiState
import com.example.ui.components.AddCustomItemDialog
import com.example.ui.components.DeleteCustomItemConfirmDialog

/**
 * Dedicated Settings management screen for viewing, adding, editing, and deleting
 * custom Feelings, Emotions, and Contributing Factors.
 * Edits and deletions strictly modify the picker catalog; past check-ins remain untouched.
 */
@Composable
fun CustomItemsSettingsScreen(
    state: SonderUiState,
    onAddCustomFeeling: (name: String, definition: String) -> Unit,
    onUpdateCustomFeeling: (id: String, name: String, definition: String) -> Unit,
    onDeleteCustomFeeling: (id: String) -> Unit,
    onAddCustomFactor: (name: String, definition: String) -> Unit,
    onUpdateCustomFactor: (id: String, name: String, definition: String) -> Unit,
    onDeleteCustomFactor: (id: String) -> Unit,
    listState: LazyListState = rememberLazyListState(),
    enableBackHandler: Boolean = true,
    onBack: () -> Unit
) {
    var activeFilter by remember { mutableIntStateOf(0) } // 0 = All, 1 = Feelings, 2 = Factors
    var searchQuery by remember { mutableStateOf("") }
    var addDialogType by remember { mutableStateOf<CustomItemType?>(null) }
    var editingItem by remember { mutableStateOf<CustomItem?>(null) }
    var deletingItem by remember { mutableStateOf<CustomItem?>(null) }

    val filteredItems = remember(state.customItems, activeFilter, searchQuery) {
        val byType = when (activeFilter) {
            1 -> state.customFeelings
            2 -> state.customFactors
            else -> state.customItems
        }
        val q = searchQuery.trim()
        if (q.isEmpty()) byType
        else byType.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.definition.contains(q, ignoreCase = true)
        }
    }

    SettingsDetailScaffold(
        title = "Custom Feelings & Factors",
        subtitle = "${state.customFeelings.size} feelings · ${state.customFactors.size} factors",
        listState = listState,
        enableBackHandler = enableBackHandler,
        onBack = onBack
    ) {
        item(key = "custom_items_intro") {
            SettingsSectionCard(title = "Manage Personal Catalog") {
                Text(
                    text = "Add, edit, or delete your personal feelings, emotions, and contributing factors. Changes affect the picker only—past check-ins and daily entries always keep their original labels.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val tabs = listOf(
                    "All (${state.customItems.size})",
                    "Feelings (${state.customFeelings.size})",
                    "Factors (${state.customFactors.size})"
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
                        tabs.forEachIndexed { idx, label ->
                            val isSelected = activeFilter == idx
                            Surface(
                                shape = CircleShape,
                                color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                                contentColor = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .weight(if (idx == 0) 0.85f else 1.075f)
                                    .clip(CircleShape)
                                    .heightIn(min = 42.dp)
                                    .clickable { activeFilter = idx }
                                    .testTag("custom_items_filter_$idx")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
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

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search custom feelings or factors…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_items_search_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { addDialogType = CustomItemType.FEELING },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_items_add_feeling")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Feeling", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { addDialogType = CustomItemType.FACTOR },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_items_add_factor")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Factor", maxLines = 1)
                    }
                }
            }
        }

        if (filteredItems.isEmpty()) {
            item(key = "custom_items_empty") {
                SettingsSectionCard(
                    title = if (searchQuery.isNotBlank()) "No matches found" else "Nothing added yet"
                ) {
                    Text(
                        text = if (searchQuery.isNotBlank()) {
                            "Try a different search term or clear the filter."
                        } else {
                            "Create custom feelings, emotions, or contributing factors above, or directly inside any Temperature or End-of-Day Check-In."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filteredItems, key = { it.id }) { item ->
                val isFeeling = item.itemType == CustomItemType.FEELING
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_item_card_${item.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = if (isFeeling) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
                                    } else {
                                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.82f)
                                    },
                                    contentColor = if (isFeeling) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    }
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (isFeeling) "Feeling" else "Factor",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                            if (item.definition.isNotBlank()) {
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = item.definition,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(
                            onClick = { editingItem = item },
                            modifier = Modifier.testTag("edit_custom_item_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Edit ${item.name}",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = { deletingItem = item },
                            modifier = Modifier.testTag("delete_custom_item_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete ${item.name}",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }

    addDialogType?.let { type ->
        val isFeeling = type == CustomItemType.FEELING
        AddCustomItemDialog(
            title = if (isFeeling) "Add Custom Feeling" else "Add Custom Factor",
            nameLabel = if (isFeeling) "Feeling or mood name" else "Factor name",
            definitionLabel = if (isFeeling) {
                "What does it feel like to you? (optional)"
            } else {
                "How does it affect you? (optional)"
            },
            onConfirm = { name, def ->
                if (isFeeling) onAddCustomFeeling(name, def) else onAddCustomFactor(name, def)
                addDialogType = null
            },
            onDismiss = { addDialogType = null }
        )
    }

    editingItem?.let { item ->
        val isFeeling = item.itemType == CustomItemType.FEELING
        AddCustomItemDialog(
            title = if (isFeeling) "Edit Custom Feeling" else "Edit Custom Factor",
            nameLabel = if (isFeeling) "Feeling or mood name" else "Factor name",
            definitionLabel = "Personal definition or note (optional)",
            initialName = item.name,
            initialDefinition = item.definition,
            confirmLabel = "Save",
            noteText = "Past check-ins and daily entries keep their original logged labels.",
            onConfirm = { name, def ->
                if (isFeeling) {
                    onUpdateCustomFeeling(item.id, name, def)
                } else {
                    onUpdateCustomFactor(item.id, name, def)
                }
                editingItem = null
            },
            onDismiss = { editingItem = null }
        )
    }

    deletingItem?.let { item ->
        val isFeeling = item.itemType == CustomItemType.FEELING
        DeleteCustomItemConfirmDialog(
            itemName = item.name,
            itemLabel = if (isFeeling) "feeling" else "factor",
            onConfirm = {
                if (isFeeling) onDeleteCustomFeeling(item.id) else onDeleteCustomFactor(item.id)
                deletingItem = null
            },
            onDismiss = { deletingItem = null }
        )
    }
}

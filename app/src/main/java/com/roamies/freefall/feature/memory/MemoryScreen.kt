package com.roamies.freefall.feature.memory

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.roamies.freefall.core.database.entity.MemoryEntity
import com.roamies.freefall.core.database.entity.ReminderEntity
import com.roamies.freefall.ui.components.PixelFrame
import com.roamies.freefall.ui.theme.RoamiesColors
import com.roamies.freefall.worker.ReminderRecurrence
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun MemoryScreen(viewModel: MemoryViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var showMemoryDialog by remember { mutableStateOf(false) }
    var editingMemory by remember { mutableStateOf<MemoryEntity?>(null) }

    var showReminderDialog by remember { mutableStateOf(false) }
    var editingReminder by remember { mutableStateOf<ReminderEntity?>(null) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshNotificationPermission()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Tab switcher: Memories | Reminders
        TabRow(
            selectedTabIndex = state.selectedTab.ordinal,
            containerColor = RoamiesColors.Panel,
            contentColor = RoamiesColors.Mint
        ) {
            MemoryTab.entries.forEach { tab ->
                Tab(
                    selected = state.selectedTab == tab,
                    onClick = { viewModel.selectTab(tab) },
                    text = {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                )
            }
        }

        // Banners
        state.errorMessage?.let { err ->
            PixelFrame(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                containerColor = RoamiesColors.DangerContainer,
                borderColor = RoamiesColors.Danger
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = RoamiesColors.Danger,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = viewModel::dismissBanner) {
                        Text("OK", color = RoamiesColors.Danger)
                    }
                }
            }
        }

        state.statusMessage?.let { msg ->
            PixelFrame(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                containerColor = RoamiesColors.Secondary,
                borderColor = RoamiesColors.MintLow
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = RoamiesColors.TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = viewModel::dismissBanner) {
                        Text("OK", color = RoamiesColors.Mint)
                    }
                }
            }
        }

        when (state.selectedTab) {
            MemoryTab.MEMORIES -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item { Spacer(modifier = Modifier.height(6.dp)) }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    editingMemory = null
                                    showMemoryDialog = true
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RoamiesColors.Mint,
                                    contentColor = RoamiesColors.OnMint
                                )
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Memory", color = RoamiesColors.OnMint)
                            }
                            if (state.memories.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = { viewModel.setForgetAllDialogVisible(true) }
                                ) {
                                    Icon(
                                        Icons.Filled.DeleteForever,
                                        contentDescription = "Forget everything",
                                        tint = RoamiesColors.Danger,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = state.memorySearchQuery,
                            onValueChange = viewModel::onSearchChanged,
                            label = { Text("Search memories") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MemoryCategories.ALL.forEach { category ->
                                FilterChip(
                                    selected = state.selectedCategory == category,
                                    onClick = { viewModel.onCategorySelected(category) },
                                    label = { Text(category.replaceFirstChar { it.uppercase() }) }
                                )
                            }
                        }
                    }

                    if (state.memories.isEmpty()) {
                        item {
                            PixelFrame(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "No approved memories saved yet. Only facts you explicitly approve are persisted here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(state.memories, key = { it.id }) { mem ->
                            PixelFrame(
                                modifier = Modifier.fillMaxWidth(),
                                containerColor = RoamiesColors.PanelElevated
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = mem.category.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RoamiesColors.Mint
                                        )
                                        Text(
                                            text = mem.title,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = mem.content,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            editingMemory = mem
                                            showMemoryDialog = true
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Edit,
                                            contentDescription = "Edit memory",
                                            tint = RoamiesColors.TextMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.deleteMemory(mem.id) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Delete,
                                            contentDescription = "Delete memory",
                                            tint = RoamiesColors.Danger,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }

            MemoryTab.REMINDERS -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item { Spacer(modifier = Modifier.height(6.dp)) }

                    if (!state.hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        item {
                            PixelFrame(
                                modifier = Modifier.fillMaxWidth(),
                                containerColor = RoamiesColors.Secondary,
                                borderColor = RoamiesColors.Warning
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Filled.Notifications,
                                        contentDescription = null,
                                        tint = RoamiesColors.Warning,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Enable notifications so reminders can alert you.",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = {
                                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    ) {
                                        Text("Allow", color = RoamiesColors.Mint)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Button(
                            onClick = {
                                editingReminder = null
                                showReminderDialog = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoamiesColors.Mint,
                                contentColor = RoamiesColors.OnMint
                            )
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("New Reminder", color = RoamiesColors.OnMint)
                        }
                    }

                    item {
                        Text("TODAY", style = MaterialTheme.typography.labelSmall, color = RoamiesColors.Mint)
                    }
                    if (state.todayReminders.isEmpty()) {
                        item {
                            Text("No reminders due today.", style = MaterialTheme.typography.bodySmall)
                        }
                    } else {
                        items(state.todayReminders, key = { it.id }) { rem ->
                            ReminderRow(
                                reminder = rem,
                                onToggleComplete = { viewModel.toggleReminderCompleted(rem) },
                                onEdit = {
                                    editingReminder = rem
                                    showReminderDialog = true
                                },
                                onDelete = { viewModel.deleteReminder(rem) }
                            )
                        }
                    }

                    item {
                        Text("UPCOMING", style = MaterialTheme.typography.labelSmall, color = RoamiesColors.Mint)
                    }
                    if (state.upcomingReminders.isEmpty()) {
                        item {
                            Text("No upcoming reminders.", style = MaterialTheme.typography.bodySmall)
                        }
                    } else {
                        items(state.upcomingReminders, key = { it.id }) { rem ->
                            ReminderRow(
                                reminder = rem,
                                onToggleComplete = { viewModel.toggleReminderCompleted(rem) },
                                onEdit = {
                                    editingReminder = rem
                                    showReminderDialog = true
                                },
                                onDelete = { viewModel.deleteReminder(rem) }
                            )
                        }
                    }

                    if (state.completedReminders.isNotEmpty()) {
                        item {
                            Text("COMPLETED", style = MaterialTheme.typography.labelSmall, color = RoamiesColors.TextMuted)
                        }
                        items(state.completedReminders, key = { it.id }) { rem ->
                            ReminderRow(
                                reminder = rem,
                                onToggleComplete = { viewModel.toggleReminderCompleted(rem) },
                                onEdit = {
                                    editingReminder = rem
                                    showReminderDialog = true
                                },
                                onDelete = { viewModel.deleteReminder(rem) }
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }

    if (showMemoryDialog) {
        MemoryEditorDialog(
            existing = editingMemory,
            onDismiss = { showMemoryDialog = false },
            onSave = { category, title, content, approved ->
                viewModel.saveMemory(editingMemory?.id, category, title, content, approved)
                showMemoryDialog = false
            }
        )
    }

    if (showReminderDialog) {
        ReminderEditorDialog(
            existing = editingReminder,
            onDismiss = { showReminderDialog = false },
            onSave = { title, notes, delayMinutes, rule ->
                viewModel.saveReminder(editingReminder, title, notes, delayMinutes, rule)
                showReminderDialog = false
            }
        )
    }

    if (state.showForgetAllDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.setForgetAllDialogVisible(false) },
            containerColor = RoamiesColors.PanelElevated,
            title = { Text("Forget Everything?") },
            text = {
                Text(
                    "This permanently deletes all saved memories from Room. They will no longer be included in future AI context."
                )
            },
            confirmButton = {
                Button(
                    onClick = viewModel::confirmForgetEverything,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoamiesColors.Danger,
                        contentColor = RoamiesColors.Background
                    )
                ) {
                    Text("Delete All")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.setForgetAllDialogVisible(false) }) {
                    Text("Cancel", color = RoamiesColors.Mint)
                }
            }
        )
    }
}

@Composable
private fun ReminderRow(
    reminder: ReminderEntity,
    onToggleComplete: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val fmt = remember { DateTimeFormatter.ofPattern("EEE d MMM · HH:mm", Locale.getDefault()) }
    val dueLabel = remember(reminder.dueAtMs) {
        Instant.ofEpochMilli(reminder.dueAtMs)
            .atZone(ZoneId.systemDefault())
            .format(fmt)
    }

    PixelFrame(
        modifier = Modifier.fillMaxWidth(),
        containerColor = if (reminder.isCompleted) RoamiesColors.Panel else RoamiesColors.PanelElevated
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onToggleComplete, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = if (reminder.isCompleted) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                    contentDescription = "Toggle completed",
                    tint = if (reminder.isCompleted) RoamiesColors.Mint else RoamiesColors.TextMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = reminder.title,
                    style = MaterialTheme.typography.titleMedium
                )
                val ruleTag = if (reminder.recurrenceRule != "NONE") " · ${reminder.recurrenceRule}" else ""
                Text(
                    text = "$dueLabel$ruleTag",
                    style = MaterialTheme.typography.labelSmall,
                    color = RoamiesColors.Mint
                )
                reminder.notes?.let {
                    Text(text = it, style = MaterialTheme.typography.bodySmall)
                }
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Filled.Edit, contentDescription = "Edit reminder", tint = RoamiesColors.TextMuted, modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete reminder", tint = RoamiesColors.Danger, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun MemoryEditorDialog(
    existing: MemoryEntity?,
    onDismiss: () -> Unit,
    onSave: (category: String, title: String, content: String, approved: Boolean) -> Unit
) {
    var category by remember { mutableStateOf(existing?.category ?: "fact") }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var content by remember { mutableStateOf(existing?.content ?: "") }
    var approved by remember { mutableStateOf(existing?.userApproved ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RoamiesColors.PanelElevated,
        title = { Text(if (existing == null) "Save Memory" else "Edit Memory") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Fact (never store passwords/keys)") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MemoryCategories.EDITABLE.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = approved, onCheckedChange = { approved = it })
                    Text(
                        text = "I approve storing this locally in Memory",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(category, title, content, approved) },
                enabled = approved && title.isNotBlank() && content.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoamiesColors.Mint,
                    contentColor = RoamiesColors.OnMint
                )
            ) {
                Text("Save", color = RoamiesColors.OnMint)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = RoamiesColors.Mint) }
        }
    )
}

@Composable
private fun ReminderEditorDialog(
    existing: ReminderEntity?,
    onDismiss: () -> Unit,
    onSave: (title: String, notes: String?, delayMinutes: Long, rule: String) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var delayMinutes by remember { mutableStateOf(60L) }
    var rule by remember { mutableStateOf(existing?.recurrenceRule ?: "NONE") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RoamiesColors.PanelElevated,
        title = { Text(if (existing == null) "New Reminder" else "Edit Reminder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Reminder title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Schedule in:", style = MaterialTheme.typography.labelSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(15L to "15m", 60L to "1h", 180L to "3h", 1440L to "Tomorrow").forEach { (mins, lbl) ->
                        FilterChip(
                            selected = delayMinutes == mins,
                            onClick = { delayMinutes = mins },
                            label = { Text(lbl) }
                        )
                    }
                }
                Text("Repeat:", style = MaterialTheme.typography.labelSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ReminderRecurrence.SUPPORTED_RULES.forEach { r ->
                        FilterChip(
                            selected = rule == r,
                            onClick = { rule = r },
                            label = { Text(r) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, notes.takeIf { it.isNotBlank() }, delayMinutes, rule) },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoamiesColors.Mint,
                    contentColor = RoamiesColors.OnMint
                )
            ) {
                Text("Schedule", color = RoamiesColors.OnMint)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = RoamiesColors.Mint) }
        }
    )
}

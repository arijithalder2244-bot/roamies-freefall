package com.roamies.freefall.feature.abilities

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import com.roamies.freefall.core.database.entity.SkillEntity
import com.roamies.freefall.feature.common.SafetyConfirmDialog
import com.roamies.freefall.ui.components.LedIndicator
import com.roamies.freefall.ui.components.PixelFrame
import com.roamies.freefall.ui.theme.RoamiesColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun AbilitiesScreen(viewModel: AbilitiesViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showEditorDialog by remember { mutableStateOf(false) }
    var editingSkill by remember { mutableStateOf<SkillEntity?>(null) }

    state.pendingConfirmation?.let { req ->
        SafetyConfirmDialog(
            request = req,
            onApprove = viewModel::approvePendingSkill,
            onDeny = viewModel::denyPendingSkill
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = state.selectedTab.ordinal,
            containerColor = RoamiesColors.Panel,
            contentColor = RoamiesColors.Mint
        ) {
            AbilitiesTab.entries.forEach { tab ->
                Tab(
                    selected = state.selectedTab == tab,
                    onClick = { viewModel.selectTab(tab) },
                    text = {
                        Text(text = tab.label, style = MaterialTheme.typography.labelLarge)
                    }
                )
            }
        }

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
            AbilitiesTab.SKILLS -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item { Spacer(modifier = Modifier.height(6.dp)) }

                    item {
                        Button(
                            onClick = {
                                editingSkill = null
                                showEditorDialog = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoamiesColors.Mint,
                                contentColor = RoamiesColors.OnMint
                            )
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Create Skill", color = RoamiesColors.OnMint)
                        }
                    }

                    if (state.skills.isEmpty()) {
                        item {
                            PixelFrame(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "No skills created yet. Skills store safe, allowlisted workflows routed through SafetyGate.",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(state.skills, key = { it.id }) { skill ->
                            PixelFrame(
                                modifier = Modifier.fillMaxWidth(),
                                containerColor = RoamiesColors.PanelElevated,
                                borderColor = if (skill.isEnabled) RoamiesColors.BorderActive else RoamiesColors.Border,
                                onClick = { viewModel.showSkillDetail(skill) }
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        LedIndicator(isOn = skill.isEnabled && skill.isTrusted)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = skill.name,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            val trustLabel = if (skill.isTrusted) "Trusted" else "Needs approval"
                                            Text(
                                                text = "${skill.category.uppercase()} · $trustLabel",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (skill.isTrusted) RoamiesColors.Mint else RoamiesColors.Warning
                                            )
                                        }
                                        Switch(
                                            checked = skill.isEnabled,
                                            onCheckedChange = { viewModel.toggleEnabled(skill, it) }
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = skill.description,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { viewModel.requestRunSkill(skill) },
                                            enabled = skill.isEnabled
                                        ) {
                                            Icon(
                                                Icons.Filled.PlayArrow,
                                                contentDescription = null,
                                                tint = RoamiesColors.Mint,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Run", color = RoamiesColors.Mint)
                                        }
                                        IconButton(
                                            onClick = {
                                                editingSkill = skill
                                                showEditorDialog = true
                                            }
                                        ) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Edit skill", tint = RoamiesColors.TextMuted)
                                        }
                                        IconButton(onClick = { viewModel.deleteSkill(skill) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Delete skill", tint = RoamiesColors.Danger)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }

            AbilitiesTab.HISTORY -> {
                val fmt = remember { DateTimeFormatter.ofPattern("d MMM HH:mm:ss", Locale.getDefault()) }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item { Spacer(modifier = Modifier.height(6.dp)) }
                    if (state.taskRuns.isEmpty()) {
                        item {
                            PixelFrame(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "No execution or SafetyGate audit records yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(state.taskRuns, key = { it.id }) { run ->
                            val ts = Instant.ofEpochMilli(run.startedAtMs)
                                .atZone(ZoneId.systemDefault())
                                .format(fmt)
                            PixelFrame(
                                modifier = Modifier.fillMaxWidth(),
                                containerColor = RoamiesColors.Panel
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = "${run.taskType.uppercase()} · ${run.status}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (run.status == "DENIED" || run.status == "FAILED") RoamiesColors.Danger else RoamiesColors.Mint,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(text = ts, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(text = run.summary, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }

    state.selectedSkillDetail?.let { detail ->
        AlertDialog(
            onDismissRequest = { viewModel.showSkillDetail(null) },
            containerColor = RoamiesColors.PanelElevated,
            title = { Text(detail.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Category: ${detail.category}",
                        style = MaterialTheme.typography.labelSmall,
                        color = RoamiesColors.Mint
                    )
                    Text(text = detail.description, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("WORKFLOW TEMPLATE", style = MaterialTheme.typography.labelSmall)
                    Text(text = detail.promptTemplate, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.showSkillDetail(null)
                    viewModel.requestRunSkill(detail)
                }) {
                    Text("Run", color = RoamiesColors.Mint)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.showSkillDetail(null) }) {
                    Text("Close", color = RoamiesColors.TextPrimary)
                }
            }
        )
    }

    if (showEditorDialog) {
        SkillEditorDialog(
            existing = editingSkill,
            onDismiss = { showEditorDialog = false },
            onSave = { name, category, desc, template, trusted ->
                viewModel.saveSkill(editingSkill, name, category, desc, template, trusted)
                showEditorDialog = false
            }
        )
    }
}

@Composable
private fun SkillEditorDialog(
    existing: SkillEntity?,
    onDismiss: () -> Unit,
    onSave: (name: String, category: String, description: String, template: String, isTrusted: Boolean) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: "workflow") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var template by remember { mutableStateOf(existing?.promptTemplate ?: "") }
    var trusted by remember { mutableStateOf(existing?.isTrusted ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RoamiesColors.PanelElevated,
        title = { Text(if (existing == null) "Create Skill" else "Edit Skill") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Skill name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = template,
                    onValueChange = { template = it },
                    label = { Text("Workflow instructions (no shell commands)") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = trusted, onCheckedChange = { trusted = it })
                    Text(
                        text = "Mark as trusted (required to run)",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, category, description, template, trusted) },
                enabled = name.isNotBlank() && description.isNotBlank() && template.isNotBlank(),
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

package com.roamies.freefall.feature.settings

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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.roamies.freefall.BuildConfig
import com.roamies.freefall.service.voice.VoiceLanguage
import com.roamies.freefall.ui.components.PixelFrame
import com.roamies.freefall.ui.theme.MonoFontFamily
import com.roamies.freefall.ui.theme.RoamiesColors

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onOpenModels: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current

    state.pendingResetAction?.let { action ->
        AlertDialog(
            onDismissRequest = viewModel::dismissResetDialog,
            containerColor = RoamiesColors.PanelElevated,
            title = { Text(action.title) },
            text = { Text(action.warning) },
            confirmButton = {
                Button(
                    onClick = viewModel::confirmResetAction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoamiesColors.Danger,
                        contentColor = RoamiesColors.Background
                    )
                ) {
                    Text(action.buttonLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissResetDialog) {
                    Text("Cancel", color = RoamiesColors.Mint)
                }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = state.selectedTab.ordinal,
            containerColor = RoamiesColors.Panel,
            contentColor = RoamiesColors.Mint,
            edgePadding = 8.dp
        ) {
            SettingsTab.entries.forEach { tab ->
                Tab(
                    selected = state.selectedTab == tab,
                    onClick = { viewModel.selectTab(tab) },
                    text = { Text(tab.label, style = MaterialTheme.typography.labelLarge) }
                )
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
            SettingsTab.GENERAL -> GeneralSettingsPane(state, viewModel, onOpenModels)
            SettingsTab.PRIVACY -> PrivacyDashboardPane(state, viewModel)
            SettingsTab.DIAGNOSTICS -> DiagnosticsPane(
                preview = state.diagnosticsPreview,
                onRefresh = viewModel::refreshDiagnostics,
                onCopy = { clipboard.setText(AnnotatedString(state.diagnosticsPreview)) }
            )
            SettingsTab.ABOUT -> AboutLicensesPane()
            SettingsTab.RESET -> ResetPane(viewModel)
        }
    }
}

@Composable
private fun GeneralSettingsPane(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    onOpenModels: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(modifier = Modifier.height(6.dp)) }

        item {
            PixelFrame(modifier = Modifier.fillMaxWidth(), containerColor = RoamiesColors.PanelElevated) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("ACTIVE AI PROVIDER", style = MaterialTheme.typography.labelSmall, color = RoamiesColors.Mint)
                        Text(state.activeProviderName, style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedButton(onClick = onOpenModels) {
                        Text("Configure", color = RoamiesColors.Mint)
                    }
                }
            }
        }

        item {
            PixelFrame(modifier = Modifier.fillMaxWidth(), containerColor = RoamiesColors.Panel) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("VOICE & SPEECH", style = MaterialTheme.typography.labelSmall, color = RoamiesColors.Mint)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val currentLang = VoiceLanguage.fromTag(state.preferences.voiceLanguageTag)
                        VoiceLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = currentLang == lang,
                                onClick = { viewModel.setVoiceLanguage(lang) },
                                label = { Text(lang.displayName) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Spoken AI replies (TTS)", modifier = Modifier.weight(1f))
                        Switch(
                            checked = state.preferences.voiceOutputEnabled,
                            onCheckedChange = viewModel::setVoiceOutputEnabled
                        )
                    }
                    Text(
                        text = "Speech rate: ${"%.2f".format(state.preferences.speechRate)}x",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Slider(
                        value = state.preferences.speechRate,
                        onValueChange = viewModel::setSpeechRate,
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = RoamiesColors.Mint,
                            activeTrackColor = RoamiesColors.Mint
                        )
                    )
                }
            }
        }

        item {
            PixelFrame(modifier = Modifier.fillMaxWidth(), containerColor = RoamiesColors.Panel) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("APPEARANCE", style = MaterialTheme.typography.labelSmall, color = RoamiesColors.Mint)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CompanionLooks.ALL.forEach { look ->
                            FilterChip(
                                selected = state.preferences.companionLook == look,
                                onClick = { viewModel.setCompanionLook(look) },
                                label = { Text(look.replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                }
            }
        }

        item {
            PixelFrame(modifier = Modifier.fillMaxWidth(), containerColor = RoamiesColors.Panel) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("MEMORY & SCREEN PREFERENCES", style = MaterialTheme.typography.labelSmall, color = RoamiesColors.Mint)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Include approved memories in chat context", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        Switch(
                            checked = state.preferences.rememberContextEnabled,
                            onCheckedChange = viewModel::setRememberContextEnabled
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Allow Screen Helper entry point", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        Switch(
                            checked = state.preferences.screenCaptureOptIn,
                            onCheckedChange = viewModel::setScreenCaptureOptIn
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun PrivacyDashboardPane(
    state: SettingsUiState,
    viewModel: SettingsViewModel
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { Spacer(modifier = Modifier.height(6.dp)) }
        item {
            PrivacyInfoCard(
                title = "LOCAL DATA STORAGE",
                body = "Chats, user-approved memories (${state.savedMemoryCount} saved), reminders, skills, and content-free token usage stay in Room on your device. No developer analytics or cloud sync are enabled."
            )
        }
        item {
            PrivacyInfoCard(
                title = "API CREDENTIAL STORAGE",
                body = "API keys are encrypted in Android Keystore via EncryptedSharedPreferences (AES256-SIV keys / AES256-GCM values). They are never stored in Room, DataStore, or diagnostic previews."
            )
        }
        item {
            PrivacyInfoCard(
                title = "EXTERNAL AI PROVIDERS",
                body = "In Offline Demo mode nothing leaves your device. When you choose Gemini, OpenRouter, or a custom endpoint, your chat prompt and any OCR text you explicitly approve are sent directly to that provider under its privacy policy."
            )
        }
        item {
            PrivacyInfoCard(
                title = "VOICE & SCREEN OCR LIMITATIONS",
                body = "Voice input uses explicit push-to-talk without saving raw audio. Screen Helper uses one-shot MediaProjection with on-device ML Kit OCR. Automated secret/password detection is best-effort — always review text before sharing."
            )
        }
        item {
            OutlinedButton(
                onClick = { viewModel.requestResetAction(ResetConfirmationAction.CLEAR_MEMORIES) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Forget All Saved Memories", color = RoamiesColors.Danger)
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun DiagnosticsPane(
    preview: String,
    onRefresh: () -> Unit,
    onCopy: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { Spacer(modifier = Modifier.height(6.dp)) }
        item {
            Text(
                text = "Preview contains device/module status only — zero API keys, prompts, OCR text, screenshots, or reminder notes.",
                style = MaterialTheme.typography.bodySmall
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onRefresh, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = RoamiesColors.Mint, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Refresh", color = RoamiesColors.TextPrimary)
                }
                Button(
                    onClick = onCopy,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoamiesColors.Mint,
                        contentColor = RoamiesColors.OnMint
                    )
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy Preview", color = RoamiesColors.OnMint)
                }
            }
        }
        item {
            PixelFrame(modifier = Modifier.fillMaxWidth(), containerColor = RoamiesColors.Background) {
                Text(
                    text = preview.ifBlank { "Tap Refresh to generate a redacted diagnostics snapshot." },
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                    color = RoamiesColors.TextPrimary,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun AboutLicensesPane() {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { Spacer(modifier = Modifier.height(6.dp)) }
        item {
            PixelFrame(modifier = Modifier.fillMaxWidth(), containerColor = RoamiesColors.PanelElevated) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Roamies Freefall", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "Version ${BuildConfig.VERSION_NAME} · com.roamies.freefall",
                        style = MaterialTheme.typography.labelSmall,
                        color = RoamiesColors.Mint
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Native Android recreation combining Roamies companion UX with Freefall safety-gate principles. AGPL-3.0 notices apply to Roamies-derived concepts/assets.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
        items(LicensesCatalog.ENTRIES) { entry ->
            PixelFrame(modifier = Modifier.fillMaxWidth(), containerColor = RoamiesColors.Panel) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(entry.component, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${entry.license} · ${entry.origin}",
                        style = MaterialTheme.typography.labelSmall,
                        color = RoamiesColors.Mint
                    )
                    Text(entry.role, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun ResetPane(viewModel: SettingsViewModel) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { Spacer(modifier = Modifier.height(6.dp)) }
        item {
            OutlinedButton(
                onClick = viewModel::resetAppearanceOnly,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Reset Appearance Only", color = RoamiesColors.TextPrimary)
            }
        }
        item {
            OutlinedButton(
                onClick = { viewModel.requestResetAction(ResetConfirmationAction.RESET_PREFERENCES) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Reset App Preferences (keep API keys)", color = RoamiesColors.TextPrimary)
            }
        }
        item {
            OutlinedButton(
                onClick = { viewModel.requestResetAction(ResetConfirmationAction.CLEAR_CONVERSATIONS) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Clear Conversation History", color = RoamiesColors.Danger)
            }
        }
        item {
            OutlinedButton(
                onClick = { viewModel.requestResetAction(ResetConfirmationAction.CLEAR_MEMORIES) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Clear Approved Memories", color = RoamiesColors.Danger)
            }
        }
        item {
            OutlinedButton(
                onClick = { viewModel.requestResetAction(ResetConfirmationAction.FULL_LOCAL_RESET) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = RoamiesColors.Danger, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Full Local Data Reset (keep API keys)", color = RoamiesColors.Danger)
            }
        }
        item {
            OutlinedButton(
                onClick = { viewModel.requestResetAction(ResetConfirmationAction.CLEAR_CREDENTIALS) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Remove Saved API Keys from Keystore", color = RoamiesColors.Danger)
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun PrivacyInfoCard(title: String, body: String) {
    PixelFrame(modifier = Modifier.fillMaxWidth(), containerColor = RoamiesColors.Panel) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = RoamiesColors.Mint)
            Text(body, style = MaterialTheme.typography.bodySmall)
        }
    }
}

package com.roamies.freefall.feature.voice

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.roamies.freefall.service.voice.VoiceLanguage
import com.roamies.freefall.service.voice.VoiceState
import com.roamies.freefall.ui.components.LedIndicator
import com.roamies.freefall.ui.components.PixelFrame
import com.roamies.freefall.ui.theme.RoamiesColors

/**
 * Push-to-talk Voice Assistant sheet shared by HomeScreen and ChatScreen.
 * Automatically stops microphone listening when dismissed or disposed.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceControlSheet(
    viewModel: VoiceViewModel,
    onTranscriptReady: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startListening()
        }
    }

    // Deliver completed speech transcript directly to Chat / Home handler.
    LaunchedEffect(state.lastTranscript) {
        if (state.lastTranscript.isNotBlank()) {
            val text = viewModel.consumeTranscript()
            onTranscriptReady(text)
        }
    }

    // Guarantee microphone is released if the user leaves the sheet.
    DisposableEffect(Unit) {
        onDispose {
            viewModel.stopListening()
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            viewModel.stopListening()
            onDismiss()
        },
        containerColor = RoamiesColors.Panel
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LedIndicator(
                    isOn = state.voiceState is VoiceState.Idle,
                    isBusy = state.voiceState is VoiceState.Listening ||
                        state.voiceState is VoiceState.Processing ||
                        state.isSpeaking
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Voice Assistant (Push-to-Talk)",
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            // Status box
            PixelFrame(
                modifier = Modifier.fillMaxWidth(),
                containerColor = RoamiesColors.PanelElevated,
                borderColor = when (state.voiceState) {
                    is VoiceState.Listening -> RoamiesColors.Mint
                    is VoiceState.Error -> RoamiesColors.Danger
                    else -> RoamiesColors.Border
                }
            ) {
                val statusText = when (val vs = state.voiceState) {
                    is VoiceState.Idle -> if (state.isSpeaking) "Speaking reply…" else "Tap the mic button to speak."
                    is VoiceState.Listening -> vs.partialText.ifBlank { "Listening (${state.language.displayName})…" }
                    is VoiceState.Processing -> "Processing speech…"
                    is VoiceState.Speaking -> "Speaking…"
                    is VoiceState.Error -> vs.message
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (state.voiceState is VoiceState.Error) RoamiesColors.Danger else RoamiesColors.TextPrimary,
                    modifier = Modifier.padding(14.dp)
                )
            }

            // Primary push-to-talk & Stop Speaking controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.voiceState is VoiceState.Listening) {
                    Button(
                        onClick = viewModel::stopListening,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoamiesColors.Danger,
                            contentColor = RoamiesColors.Background
                        )
                    ) {
                        Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Stop Mic")
                    }
                } else {
                    Button(
                        onClick = {
                            if (viewModel.hasMicrophonePermission()) {
                                viewModel.startListening()
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoamiesColors.Mint,
                            contentColor = RoamiesColors.OnMint
                        )
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tap to Talk", color = RoamiesColors.OnMint)
                    }
                }

                if (state.isSpeaking) {
                    OutlinedButton(onClick = viewModel::stopSpeaking) {
                        Icon(
                            Icons.Filled.VolumeOff,
                            contentDescription = "Stop speaking",
                            tint = RoamiesColors.Warning,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Stop", color = RoamiesColors.Warning)
                    }
                }
            }

            // Language selector: English, Hindi, Bengali
            Text("LANGUAGE", style = MaterialTheme.typography.labelSmall, color = RoamiesColors.Mint)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VoiceLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = state.language == lang,
                        onClick = { viewModel.selectLanguage(lang) },
                        label = { Text(lang.displayName) }
                    )
                }
            }

            if (state.ttsAvailability.isFallback && state.ttsAvailability.message != null) {
                Text(
                    text = state.ttsAvailability.message.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = RoamiesColors.Warning
                )
            }

            // Spoken replies toggle & speed slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Spoken AI replies (TTS)",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = state.voiceOutputEnabled,
                    onCheckedChange = viewModel::setVoiceOutputEnabled
                )
            }

            Text(
                text = "Speech rate: ${"%.2f".format(state.speechRate)}x",
                style = MaterialTheme.typography.labelSmall
            )
            Slider(
                value = state.speechRate,
                onValueChange = viewModel::onSpeechRateChanged,
                valueRange = 0.5f..2.0f,
                colors = SliderDefaults.colors(
                    thumbColor = RoamiesColors.Mint,
                    activeTrackColor = RoamiesColors.Mint
                )
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

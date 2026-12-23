package com.roamies.freefall.feature.chat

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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.roamies.freefall.core.database.entity.MessageEntity
import com.roamies.freefall.feature.cards.VisualCardParser
import com.roamies.freefall.feature.cards.VisualCardView
import com.roamies.freefall.feature.common.SafetyConfirmDialog
import com.roamies.freefall.feature.voice.VoiceControlSheet
import com.roamies.freefall.feature.voice.VoiceViewModel
import com.roamies.freefall.ui.components.LedIndicator
import com.roamies.freefall.ui.components.PixelFrame
import com.roamies.freefall.ui.theme.RoamiesColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    voiceViewModel: VoiceViewModel,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val voiceState by voiceViewModel.uiState.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()
    var showVoiceSheet by remember { mutableStateOf(false) }

    LaunchedEffect(state.messages.size, state.streamingBuffer) {
        val total = state.messages.size + if (state.isStreaming) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    state.pendingConfirmation?.let { request ->
        SafetyConfirmDialog(
            request = request,
            onApprove = viewModel::approvePendingAction,
            onDeny = viewModel::denyPendingAction
        )
    }

    if (showVoiceSheet) {
        VoiceControlSheet(
            viewModel = voiceViewModel,
            onTranscriptReady = { transcript ->
                showVoiceSheet = false
                viewModel.onInputChanged(transcript)
                viewModel.sendMessage()
            },
            onDismiss = { showVoiceSheet = false }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PixelFrame(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            containerColor = RoamiesColors.Panel,
            borderColor = RoamiesColors.BorderActive
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    voiceViewModel.stopSpeaking()
                    onNavigateBack()
                }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = RoamiesColors.Mint
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LedIndicator(isOn = !state.isStreaming, isBusy = state.isStreaming || voiceState.isSpeaking)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = state.activeProviderName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = "${state.activeModelName}${if (state.isOfflineDemo) " · Offline Demo" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = RoamiesColors.Mint
                    )
                }
                if (voiceState.isSpeaking) {
                    IconButton(onClick = voiceViewModel::stopSpeaking) {
                        Icon(
                            imageVector = Icons.Filled.VolumeOff,
                            contentDescription = "Stop speaking",
                            tint = RoamiesColors.Warning
                        )
                    }
                }
                IconButton(onClick = { viewModel.toggleHistorySheet(true) }) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = "Conversation history",
                        tint = RoamiesColors.TextPrimary
                    )
                }
                IconButton(onClick = viewModel::startNewConversation) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "New chat",
                        tint = RoamiesColors.Mint
                    )
                }
            }
        }

        state.lastError?.let { err ->
            PixelFrame(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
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

        state.noticeMessage?.let { msg ->
            PixelFrame(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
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

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.messages.isEmpty() && !state.isStreaming) {
                item {
                    EmptyChatCard(
                        isOfflineDemo = state.isOfflineDemo,
                        onPromptPick = { prompt ->
                            viewModel.onInputChanged(prompt)
                            viewModel.sendMessage()
                        }
                    )
                }
            }

            items(state.messages, key = { it.id }) { msg ->
                ChatMessageCard(
                    message = msg,
                    isStreaming = state.isStreaming,
                    isSpeaking = voiceState.isSpeaking,
                    onCopy = { clipboard.setText(AnnotatedString(msg.content)) },
                    onEdit = { viewModel.beginEditMessage(msg) },
                    onRegenerate = { viewModel.regenerateAssistantMessage(msg) },
                    onSpeakToggle = {
                        if (voiceState.isSpeaking) {
                            voiceViewModel.stopSpeaking()
                        } else {
                            voiceViewModel.speak(msg.content)
                        }
                    }
                )
            }

            if (state.isStreaming) {
                item {
                    PixelFrame(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = RoamiesColors.PanelElevated,
                        borderColor = RoamiesColors.Mint
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                LedIndicator(isOn = false, isBusy = true)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "STREAMING…",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RoamiesColors.Mint
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            if (state.streamingBuffer.isNotEmpty()) {
                                MarkdownContent(markdown = state.streamingBuffer)
                            } else {
                                Text(
                                    text = "Waiting for first token…",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(6.dp)) }
        }

        if (state.editingMessageId != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Editing message — sending will regenerate from this point",
                    style = MaterialTheme.typography.labelSmall,
                    color = RoamiesColors.Warning,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = viewModel::cancelEdit, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Cancel edit",
                        tint = RoamiesColors.Warning,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = { showVoiceSheet = true },
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Mic,
                    contentDescription = "Push to talk",
                    tint = RoamiesColors.Mint
                )
            }
            OutlinedTextField(
                value = state.inputText,
                onValueChange = viewModel::onInputChanged,
                placeholder = { Text("Ask Roamies…") },
                maxLines = 4,
                modifier = Modifier.weight(1f)
            )
            if (state.isStreaming) {
                Button(
                    onClick = viewModel::stopGeneration,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoamiesColors.Danger,
                        contentColor = RoamiesColors.Background
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Stop,
                        contentDescription = "Stop generation",
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                Button(
                    onClick = viewModel::sendMessage,
                    enabled = state.inputText.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoamiesColors.Mint,
                        contentColor = RoamiesColors.OnMint
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    if (state.showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.toggleHistorySheet(false) },
            containerColor = RoamiesColors.Panel
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = "Conversation History",
                    style = MaterialTheme.typography.headlineSmall
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = state.historySearchQuery,
                    onValueChange = viewModel::onHistorySearchChanged,
                    label = { Text("Search conversations") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))

                if (state.historyConversations.isEmpty()) {
                    Text(
                        text = "No conversations found.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height(320.dp)
                    ) {
                        items(state.historyConversations, key = { it.id }) { conv ->
                            PixelFrame(
                                modifier = Modifier.fillMaxWidth(),
                                containerColor = RoamiesColors.PanelElevated,
                                onClick = { viewModel.loadConversation(conv.id) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = conv.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = conv.modelName,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                    IconButton(onClick = { viewModel.archiveConversation(conv) }) {
                                        Icon(
                                            imageVector = Icons.Filled.Archive,
                                            contentDescription = "Archive",
                                            tint = RoamiesColors.TextMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(onClick = { viewModel.deleteConversation(conv.id) }) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = "Delete",
                                            tint = RoamiesColors.Danger,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun EmptyChatCard(
    isOfflineDemo: Boolean,
    onPromptPick: (String) -> Unit
) {
    PixelFrame(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
        containerColor = RoamiesColors.Panel
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (isOfflineDemo) "Offline Demo Chat Ready" else "Start a Conversation",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = if (isOfflineDemo) {
                    "You are running DemoProvider with zero network calls. Switch to Gemini, OpenRouter, or Ollama anytime in the Model tab."
                } else {
                    "Streaming replies are saved locally in Room. Proposed actions always pass through SafetyGate."
                },
                style = MaterialTheme.typography.bodySmall
            )
            OutlinedButton(
                onClick = { onPromptPick("How does SafetyGate protect me?") },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("How does SafetyGate protect me?", color = RoamiesColors.Mint)
            }
            OutlinedButton(
                onClick = { onPromptPick("Explain memory and reminders") },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Explain memory and reminders", color = RoamiesColors.TextPrimary)
            }
        }
    }
}

@Composable
private fun ChatMessageCard(
    message: MessageEntity,
    isStreaming: Boolean,
    isSpeaking: Boolean,
    onCopy: () -> Unit,
    onEdit: () -> Unit,
    onRegenerate: () -> Unit,
    onSpeakToggle: () -> Unit
) {
    val isUser = message.role == "user"
    val parsedCards = remember(message.content) {
        if (isUser) {
            emptyList()
        } else {
            VisualCardParser.extractCardJsonBlocks(message.content)
                .mapNotNull { VisualCardParser.parseAndValidate(it) }
        }
    }
    val displayMarkdown = remember(message.content, parsedCards) {
        if (parsedCards.isNotEmpty()) {
            VisualCardParser.stripCardBlocks(message.content)
        } else {
            message.content
        }
    }

    PixelFrame(
        modifier = Modifier.fillMaxWidth(),
        containerColor = if (isUser) RoamiesColors.Secondary else RoamiesColors.PanelElevated,
        borderColor = if (isUser) RoamiesColors.BorderActive else RoamiesColors.Border
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (isUser) "YOU" else "ROAMIES",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isUser) RoamiesColors.MintHigh else RoamiesColors.Mint,
                    modifier = Modifier.weight(1f)
                )
                if (!isUser && message.tokenCount > 0) {
                    val lat = message.latencyMs?.let { " · ${it}ms" }.orEmpty()
                    Text(
                        text = "${message.tokenCount} tok$lat",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            if (isUser) {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = RoamiesColors.TextPrimary
                )
            } else {
                if (displayMarkdown.isNotBlank()) {
                    MarkdownContent(markdown = displayMarkdown)
                }
                parsedCards.forEach { card ->
                    Spacer(modifier = Modifier.height(8.dp))
                    VisualCardView(card = card)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onCopy, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = "Copy message",
                        tint = RoamiesColors.TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                }
                if (isUser && !isStreaming) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit message",
                            tint = RoamiesColors.TextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                if (!isUser && !isStreaming) {
                    IconButton(onClick = onSpeakToggle, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                            contentDescription = if (isSpeaking) "Stop speaking" else "Speak message",
                            tint = if (isSpeaking) RoamiesColors.Warning else RoamiesColors.Mint,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    IconButton(onClick = onRegenerate, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Regenerate response",
                            tint = RoamiesColors.TextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

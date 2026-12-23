package com.roamies.freefall.feature.home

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
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Screenshot
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.roamies.freefall.ui.components.LedIndicator
import com.roamies.freefall.ui.components.PixelFrame
import com.roamies.freefall.ui.navigation.Screen
import com.roamies.freefall.ui.theme.RoamiesColors

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateToTab: (Screen) -> Unit,
    onOpenChat: (String?) -> Unit,
    onOpenVoice: () -> Unit,
    onOpenScreenHelper: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(modifier = Modifier.height(8.dp)) }

        item {
            PixelFrame(
                modifier = Modifier.fillMaxWidth(),
                containerColor = RoamiesColors.Panel,
                borderColor = RoamiesColors.BorderActive
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LedIndicator(
                            isOn = state.companionStatus == CompanionStatus.IDLE,
                            isBusy = state.companionStatus == CompanionStatus.THINKING ||
                                state.companionStatus == CompanionStatus.LISTENING
                        )
                        Text(
                            text = state.companionStatus.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = RoamiesColors.Mint
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = "SafetyGate status",
                            tint = if (state.safetyGateEnabled) RoamiesColors.Mint else RoamiesColors.Danger,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (state.safetyGateEnabled) "GATE ON" else "GATE OFF",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.safetyGateEnabled) RoamiesColors.Mint else RoamiesColors.Danger
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = state.greeting,
                        style = MaterialTheme.typography.displaySmall
                    )
                    Text(
                        text = state.dateLabel,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        item {
            Button(
                onClick = { onOpenChat(null) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoamiesColors.Mint,
                    contentColor = RoamiesColors.OnMint
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.Chat,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "New Chat",
                    style = MaterialTheme.typography.labelLarge,
                    color = RoamiesColors.OnMint
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenVoice,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = null,
                        tint = RoamiesColors.Mint,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Voice",
                        style = MaterialTheme.typography.labelLarge,
                        color = RoamiesColors.TextPrimary
                    )
                }
                OutlinedButton(
                    onClick = onOpenScreenHelper,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Screenshot,
                        contentDescription = null,
                        tint = RoamiesColors.Mint,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Screen",
                        style = MaterialTheme.typography.labelLarge,
                        color = RoamiesColors.TextPrimary
                    )
                }
            }
        }

        state.statusNotice?.let { notice ->
            item {
                PixelFrame(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = RoamiesColors.Secondary,
                    borderColor = RoamiesColors.MintLow
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = notice,
                            style = MaterialTheme.typography.bodySmall,
                            color = RoamiesColors.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = viewModel::dismissNotice) {
                            Text("OK", color = RoamiesColors.Mint)
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = "MODEL",
                    value = state.activeModelName,
                    icon = Icons.Filled.Memory,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateToTab(Screen.Model) }
                )
                MetricTile(
                    label = "MEMORY",
                    value = "${state.savedMemoryCount} saved",
                    icon = Icons.Filled.Shield,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateToTab(Screen.Memory) }
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = "TOKENS TODAY",
                    value = state.tokensUsedToday.toString(),
                    icon = null,
                    modifier = Modifier.weight(1f),
                    onClick = null
                )
                MetricTile(
                    label = "LAST LATENCY",
                    value = state.lastLatencyMs?.let { "${it} ms" } ?: "—",
                    icon = null,
                    modifier = Modifier.weight(1f),
                    onClick = null
                )
            }
        }

        item {
            Text(
                text = "RECENT CONVERSATIONS",
                style = MaterialTheme.typography.labelSmall,
                color = RoamiesColors.Mint,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        if (state.recentConversations.isEmpty()) {
            item {
                PixelFrame(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = RoamiesColors.Panel,
                    onClick = { onOpenChat(null) }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "No conversations yet",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap New Chat to start an offline DemoProvider or live AI conversation.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        } else {
            items(state.recentConversations, key = { it.id }) { item ->
                PixelFrame(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onOpenChat(item.id) }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = item.updatedLabel,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.lastMessagePreview,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    icon: ImageVector?,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)?
) {
    PixelFrame(
        modifier = modifier,
        containerColor = RoamiesColors.PanelElevated,
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = RoamiesColors.Mint,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = RoamiesColors.TextPrimary
            )
        }
    }
}

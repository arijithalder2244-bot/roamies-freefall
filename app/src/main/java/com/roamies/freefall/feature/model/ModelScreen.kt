package com.roamies.freefall.feature.model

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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.roamies.freefall.ui.components.LedIndicator
import com.roamies.freefall.ui.components.PixelFrame
import com.roamies.freefall.ui.theme.RoamiesColors

@Composable
fun ModelScreen(viewModel: ModelViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddServer by remember { mutableStateOf(false) }
    var customName by remember { mutableStateOf("") }
    var customUrl by remember { mutableStateOf("http://127.0.0.1:1234/v1") }
    var customModel by remember { mutableStateOf("local-model") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(modifier = Modifier.height(8.dp)) }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI Providers",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "API keys are encrypted in Android Keystore",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                OutlinedButton(onClick = { showAddServer = !showAddServer }) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        tint = RoamiesColors.Mint,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Server", color = RoamiesColors.TextPrimary)
                }
            }
        }

        if (showAddServer) {
            item {
                PixelFrame(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = RoamiesColors.PanelElevated,
                    borderColor = RoamiesColors.BorderActive
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "ADD OPENAI-COMPATIBLE SERVER",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoamiesColors.Mint
                        )
                        OutlinedTextField(
                            value = customName,
                            onValueChange = { customName = it },
                            label = { Text("Server name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = customUrl,
                            onValueChange = { customUrl = it },
                            label = { Text("Base URL (HTTPS or local HTTP)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = customModel,
                            onValueChange = { customModel = it },
                            label = { Text("Default model") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                viewModel.addCustomOpenAiServer(customName, customUrl, customModel)
                                showAddServer = false
                                customName = ""
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoamiesColors.Mint,
                                contentColor = RoamiesColors.OnMint
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Save Custom Server", color = RoamiesColors.OnMint)
                        }
                    }
                }
            }
        }

        // Provider cards
        items(state.providers, key = { it.entity.id }) { item ->
            val isSelected = item.entity.id == state.selectedProviderId
            PixelFrame(
                modifier = Modifier.fillMaxWidth(),
                containerColor = if (isSelected) RoamiesColors.PanelElevated else RoamiesColors.Panel,
                borderColor = when {
                    item.entity.isActive -> RoamiesColors.Mint
                    isSelected -> RoamiesColors.BorderActive
                    else -> RoamiesColors.Border
                },
                onClick = { viewModel.selectProvider(item.entity.id) }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LedIndicator(isOn = item.entity.isActive)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.entity.displayName,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${item.entity.defaultModel} · ${if (item.entity.requiresApiKey) item.maskedKeyLabel else "No key needed"}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (item.entity.isActive) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Active provider",
                            tint = RoamiesColors.Mint,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        TextButton(onClick = { viewModel.setActiveProvider(item.entity.id) }) {
                            Text("Use", color = RoamiesColors.Mint)
                        }
                    }
                }
            }
        }

        // Selected provider editor
        state.selectedItem?.let { selected ->
            item {
                PixelFrame(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = RoamiesColors.Panel,
                    borderColor = RoamiesColors.BorderActive
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "CONFIGURE: ${selected.entity.displayName.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoamiesColors.Mint
                        )

                        OutlinedTextField(
                            value = state.editModelName,
                            onValueChange = viewModel::onModelNameChanged,
                            label = { Text("Model name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (selected.entity.providerType != "demo") {
                            OutlinedTextField(
                                value = state.editBaseUrl,
                                onValueChange = viewModel::onBaseUrlChanged,
                                label = { Text("Endpoint URL") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = state.editApiKeyInput,
                                onValueChange = viewModel::onApiKeyInputChanged,
                                label = {
                                    Text(
                                        if (selected.hasKeySaved) {
                                            "Replace API key (${selected.maskedKeyLabel})"
                                        } else {
                                            "API key (optional for local Ollama)"
                                        }
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Key,
                                        contentDescription = null,
                                        tint = RoamiesColors.Mint
                                    )
                                },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (selected.hasKeySaved) {
                                TextButton(onClick = { viewModel.removeApiKey(selected.entity.id) }) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = null,
                                        tint = RoamiesColors.Danger,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Remove saved key", color = RoamiesColors.Danger)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = viewModel::testConnection,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.NetworkCheck,
                                    contentDescription = null,
                                    tint = RoamiesColors.Mint,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Test", color = RoamiesColors.TextPrimary)
                            }
                            Button(
                                onClick = viewModel::saveConfiguration,
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RoamiesColors.Mint,
                                    contentColor = RoamiesColors.OnMint
                                )
                            ) {
                                Text("Save", color = RoamiesColors.OnMint)
                            }
                        }
                    }
                }
            }
        }

        // Connection test banner
        state.testBanner?.let { banner ->
            item {
                val border = when (banner.isSuccess) {
                    true -> RoamiesColors.Mint
                    false -> RoamiesColors.Danger
                    null -> RoamiesColors.BorderActive
                }
                PixelFrame(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = RoamiesColors.Secondary,
                    borderColor = border
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (banner.isTesting) {
                            CircularProgressIndicator(
                                color = RoamiesColors.Mint,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = banner.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (banner.isSuccess == false) RoamiesColors.Danger else RoamiesColors.TextPrimary
                        )
                    }
                }
            }
        }

        state.errorMessage?.let { err ->
            item {
                PixelFrame(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = RoamiesColors.DangerContainer,
                    borderColor = RoamiesColors.Danger
                ) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = RoamiesColors.Danger,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        state.statusMessage?.let { msg ->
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
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = RoamiesColors.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = viewModel::clearMessages) {
                            Text("OK", color = RoamiesColors.Mint)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

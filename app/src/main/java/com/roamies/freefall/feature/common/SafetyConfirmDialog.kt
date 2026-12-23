package com.roamies.freefall.feature.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.roamies.freefall.core.safety.ConfirmationRequest
import com.roamies.freefall.ui.components.PixelFrame
import com.roamies.freefall.ui.theme.RoamiesColors

/**
 * Explicit user-confirmation dialog shown whenever SafetyGate returns
 * REQUIRE_CONFIRMATION. Dismissing back defaults to DENY (fail closed).
 */
@Composable
fun SafetyConfirmDialog(
    request: ConfirmationRequest,
    onApprove: () -> Unit,
    onDeny: () -> Unit
) {
    Dialog(
        onDismissRequest = onDeny,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        PixelFrame(
            modifier = Modifier.fillMaxWidth(),
            containerColor = RoamiesColors.PanelElevated,
            borderColor = RoamiesColors.Warning,
            borderWidth = 2.dp
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = "Safety confirmation required",
                        tint = RoamiesColors.Warning,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "CONFIRMATION REQUIRED",
                        style = MaterialTheme.typography.labelLarge,
                        color = RoamiesColors.Warning
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = request.verdict.reason,
                    style = MaterialTheme.typography.bodyMedium,
                    color = RoamiesColors.TextPrimary
                )

                Spacer(modifier = Modifier.height(8.dp))
                PixelFrame(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = RoamiesColors.Background,
                    borderColor = RoamiesColors.Border
                ) {
                    Text(
                        text = request.verdict.redactedSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = RoamiesColors.Mint,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDeny,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Deny",
                            style = MaterialTheme.typography.labelLarge,
                            color = RoamiesColors.Danger
                        )
                    }
                    Button(
                        onClick = onApprove,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoamiesColors.Mint,
                            contentColor = RoamiesColors.OnMint
                        )
                    ) {
                        Text(
                            text = "Approve",
                            style = MaterialTheme.typography.labelLarge,
                            color = RoamiesColors.OnMint
                        )
                    }
                }
            }
        }
    }
}

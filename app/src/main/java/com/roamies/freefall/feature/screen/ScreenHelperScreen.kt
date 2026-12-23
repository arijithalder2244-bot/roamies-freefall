package com.roamies.freefall.feature.screen

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Screenshot
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.roamies.freefall.service.screen.ScreenCaptureService
import com.roamies.freefall.service.screen.ScreenCaptureStatus
import com.roamies.freefall.ui.components.LedIndicator
import com.roamies.freefall.ui.components.PixelFrame
import com.roamies.freefall.ui.theme.RoamiesColors

/**
 * Privacy-first Screen Helper screen.
 *
 * - Never starts capture automatically.
 * - Requires explicit Android MediaProjection system consent every session.
 * - Displays OCR output for user review before sharing anything with an AI provider.
 */
@Composable
fun ScreenHelperScreen(
    onNavigateBack: () -> Unit,
    onSendReviewedOcrToChat: (String) -> Unit
) {
    val context = LocalContext.current
    val status by ScreenCaptureService.status.collectAsStateWithLifecycle()
    val ocrResult by ScreenCaptureService.latestOcr.collectAsStateWithLifecycle()
    var confirmShare by remember(ocrResult) { mutableStateOf(false) }

    val projectionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val serviceIntent = Intent(context, ScreenCaptureService::class.java).apply {
                putExtra(ScreenCaptureService.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(ScreenCaptureService.EXTRA_RESULT_DATA, result.data)
            }
            ContextCompat.startForegroundService(context, serviceIntent)
        } else {
            ScreenCaptureService.reportPermissionDenied()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(modifier = Modifier.height(6.dp)) }

        // Header
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = RoamiesColors.Mint
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Screen Helper",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "One-shot, user-consented on-device OCR",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        // Status & Capture controls
        item {
            PixelFrame(
                modifier = Modifier.fillMaxWidth(),
                containerColor = RoamiesColors.Panel,
                borderColor = when (status) {
                    is ScreenCaptureStatus.Capturing -> RoamiesColors.Mint
                    is ScreenCaptureStatus.Error -> RoamiesColors.Danger
                    is ScreenCaptureStatus.Held -> RoamiesColors.Warning
                    ScreenCaptureStatus.Idle -> RoamiesColors.BorderActive
                }
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LedIndicator(
                            isOn = status is ScreenCaptureStatus.Idle,
                            isBusy = status is ScreenCaptureStatus.Capturing
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        val statusLabel = when (val s = status) {
                            ScreenCaptureStatus.Idle -> "Idle · No active screen capture"
                            ScreenCaptureStatus.Capturing -> "Capturing one frame via MediaProjection…"
                            is ScreenCaptureStatus.Held -> "Paused: ${s.reason}"
                            is ScreenCaptureStatus.Error -> s.message
                        }
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = when (status) {
                                is ScreenCaptureStatus.Error -> RoamiesColors.Danger
                                is ScreenCaptureStatus.Held -> RoamiesColors.Warning
                                else -> RoamiesColors.TextPrimary
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val mpm = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                                projectionLauncher.launch(mpm.createScreenCaptureIntent())
                            },
                            enabled = status !is ScreenCaptureStatus.Capturing,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoamiesColors.Mint,
                                contentColor = RoamiesColors.OnMint
                            )
                        ) {
                            Icon(Icons.Filled.Screenshot, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Start Capture", color = RoamiesColors.OnMint)
                        }
                        if (status is ScreenCaptureStatus.Capturing) {
                            OutlinedButton(onClick = { ScreenCaptureService.stop(context) }) {
                                Icon(Icons.Filled.Stop, contentDescription = null, tint = RoamiesColors.Danger)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Stop", color = RoamiesColors.Danger)
                            }
                        }
                    }
                }
            }
        }

        // OCR review card (never uploaded automatically)
        ocrResult?.let { ocr ->
            item {
                val hasSensitive = ocr.containsSensitiveHint()
                PixelFrame(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = RoamiesColors.PanelElevated,
                    borderColor = if (hasSensitive) RoamiesColors.Warning else RoamiesColors.BorderActive
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "EXTRACTED TEXT (${ocr.lines.size} lines · ${ocr.frameWidth}x${ocr.frameHeight})",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoamiesColors.Mint,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { ScreenCaptureService.clearLatestOcr() },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "Discard OCR text",
                                    tint = RoamiesColors.Danger,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        if (hasSensitive) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = RoamiesColors.Warning,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Possible sensitive content detected (password/OTP/key). Review carefully before sharing.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RoamiesColors.Warning
                                )
                            }
                        }

                        PixelFrame(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = RoamiesColors.Background
                        ) {
                            Text(
                                text = if (ocr.isEmpty) "(No readable text detected on screen.)" else ocr.fullText,
                                style = MaterialTheme.typography.bodySmall,
                                color = RoamiesColors.TextPrimary,
                                modifier = Modifier.padding(12.dp)
                            )
                        }

                        if (!ocr.isEmpty) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = confirmShare,
                                    onCheckedChange = { confirmShare = it }
                                )
                                Text(
                                    text = "I reviewed this text and approve sending it to my active AI provider",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Button(
                                onClick = {
                                    val prompt = ocr.buildChatPrompt()
                                    ScreenCaptureService.clearLatestOcr()
                                    onSendReviewedOcrToChat(prompt)
                                },
                                enabled = confirmShare,
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RoamiesColors.Mint,
                                    contentColor = RoamiesColors.OnMint
                                )
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Confirm & Send OCR to Chat", color = RoamiesColors.OnMint)
                            }
                        }
                    }
                }
            }
        }

        // Honest privacy & Android limitations disclosure
        item {
            PixelFrame(
                modifier = Modifier.fillMaxWidth(),
                containerColor = RoamiesColors.Panel
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "PRIVACY & ANDROID LIMITATIONS",
                        style = MaterialTheme.typography.labelSmall,
                        color = RoamiesColors.Mint
                    )
                    Text(
                        text = "• Screenshots stay strictly in memory and are never saved to disk or uploaded automatically.\n" +
                            "• Android blanks FLAG_SECURE windows (banking, DRM, password prompts) automatically.\n" +
                            "• Privileged AccessibilityService is intentionally omitted in this build to avoid granting continuous cross-app screen reading.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

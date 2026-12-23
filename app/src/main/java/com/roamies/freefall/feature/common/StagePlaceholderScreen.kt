package com.roamies.freefall.feature.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.roamies.freefall.ui.components.LedIndicator
import com.roamies.freefall.ui.components.PixelFrame
import com.roamies.freefall.ui.theme.RoamiesColors

/**
 * Temporary route host used in Stage 1 so bottom navigation compiles cleanly.
 * Each tab is replaced with its full module in its assigned stage.
 */
@Composable
fun StagePlaceholderScreen(
    title: String,
    plannedStage: String,
    summary: String
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PixelFrame(
            modifier = Modifier.fillMaxWidth(),
            containerColor = RoamiesColors.Panel,
            borderColor = RoamiesColors.BorderActive
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                LedIndicator(isOn = false, isBusy = true)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = plannedStage.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = RoamiesColors.Mint
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

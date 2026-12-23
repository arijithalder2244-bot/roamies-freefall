package com.roamies.freefall.feature.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.roamies.freefall.ui.components.PixelFrame
import com.roamies.freefall.ui.theme.RoamiesColors

@Composable
fun VisualCardView(
    card: VisualCard,
    modifier: Modifier = Modifier
) {
    when (card) {
        is VisualCard.BarChartCard -> BarChartCardView(card, modifier)
        is VisualCard.TimelineCard -> TimelineCardView(card, modifier)
        is VisualCard.ChecklistCard -> ChecklistCardView(card, modifier)
        is VisualCard.QuizCard -> QuizCardView(card, modifier)
    }
}

@Composable
private fun BarChartCardView(card: VisualCard.BarChartCard, modifier: Modifier) {
    val maxVal = remember(card) { card.items.maxOfOrNull { it.value }?.takeIf { it > 0.0 } ?: 1.0 }

    PixelFrame(
        modifier = modifier.fillMaxWidth(),
        containerColor = RoamiesColors.Panel,
        borderColor = RoamiesColors.BorderActive
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "CHART · ${card.title.uppercase()}",
                style = MaterialTheme.typography.labelSmall,
                color = RoamiesColors.Mint
            )
            card.items.forEach { item ->
                val fraction = (item.value / maxVal).toFloat().coerceIn(0f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = RoamiesColors.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        val suffix = if (card.unit.isNotBlank()) " ${card.unit}" else ""
                        Text(
                            text = "${"%.1f".format(item.value)}$suffix",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoamiesColors.Mint
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .background(RoamiesColors.Background, RoundedCornerShape(3.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction)
                                .height(10.dp)
                                .background(RoamiesColors.Mint, RoundedCornerShape(3.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineCardView(card: VisualCard.TimelineCard, modifier: Modifier) {
    PixelFrame(
        modifier = modifier.fillMaxWidth(),
        containerColor = RoamiesColors.Panel,
        borderColor = RoamiesColors.BorderActive
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "TIMELINE · ${card.title.uppercase()}",
                style = MaterialTheme.typography.labelSmall,
                color = RoamiesColors.Mint
            )
            card.events.forEach { event ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(RoamiesColors.Mint, CircleShape)
                        )
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(26.dp)
                                .background(RoamiesColors.BorderActive)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = event.timeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = RoamiesColors.Mint
                        )
                        Text(
                            text = event.title,
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (event.detail.isNotBlank()) {
                            Text(
                                text = event.detail,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChecklistCardView(card: VisualCard.ChecklistCard, modifier: Modifier) {
    val checkedState = remember(card.id) {
        mutableStateMapOf<String, Boolean>().apply {
            card.items.forEach { put(it.id, it.checked) }
        }
    }
    val completedCount = card.items.count { checkedState[it.id] == true }

    PixelFrame(
        modifier = modifier.fillMaxWidth(),
        containerColor = RoamiesColors.Panel,
        borderColor = RoamiesColors.BorderActive
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "CHECKLIST · ${card.title.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = RoamiesColors.Mint,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "$completedCount/${card.items.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = RoamiesColors.TextPrimary
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            card.items.forEach { item ->
                val isChecked = checkedState[item.id] == true
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isChecked,
                        onCheckedChange = { checkedState[item.id] = it },
                        colors = CheckboxDefaults.colors(checkedColor = RoamiesColors.Mint)
                    )
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isChecked) RoamiesColors.TextMuted else RoamiesColors.TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun QuizCardView(card: VisualCard.QuizCard, modifier: Modifier) {
    val selectedAnswers = remember(card.title) { mutableStateMapOf<Int, Int>() }
    var submitted by remember(card.title) { mutableStateOf(false) }

    val score = if (submitted) VisualCardParser.calculateQuizScore(card, selectedAnswers) else 0

    PixelFrame(
        modifier = modifier.fillMaxWidth(),
        containerColor = RoamiesColors.Panel,
        borderColor = RoamiesColors.BorderActive
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "QUIZ · ${card.title.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = RoamiesColors.Mint,
                    modifier = Modifier.weight(1f)
                )
                if (submitted) {
                    Text(
                        text = "Score: $score/${card.questions.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = RoamiesColors.MintHigh
                    )
                }
            }

            card.questions.forEachIndexed { qIdx, q ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${qIdx + 1}. ${q.question}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    q.options.forEachIndexed { oIdx, option ->
                        val picked = selectedAnswers[qIdx] == oIdx
                        val labelColor = when {
                            !submitted -> RoamiesColors.TextPrimary
                            oIdx == q.correctIndex -> RoamiesColors.Mint
                            picked -> RoamiesColors.Danger
                            else -> RoamiesColors.TextMuted
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = picked,
                                onClick = { if (!submitted) selectedAnswers[qIdx] = oIdx },
                                colors = RadioButtonDefaults.colors(selectedColor = RoamiesColors.Mint)
                            )
                            Text(
                                text = option,
                                style = MaterialTheme.typography.bodySmall,
                                color = labelColor
                            )
                        }
                    }
                    if (submitted && q.explanation.isNotBlank()) {
                        Text(
                            text = q.explanation,
                            style = MaterialTheme.typography.bodySmall,
                            color = RoamiesColors.TextMuted
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!submitted) {
                    OutlinedButton(
                        onClick = { submitted = true },
                        enabled = selectedAnswers.size == card.questions.size
                    ) {
                        Text("Check Answers", color = RoamiesColors.Mint)
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            selectedAnswers.clear()
                            submitted = false
                        }
                    ) {
                        Text("Retry Quiz", color = RoamiesColors.TextPrimary)
                    }
                }
            }
        }
    }
}

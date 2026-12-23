package com.roamies.freefall.feature.cards

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class BarChartItem(
    val label: String,
    val value: Double
)

@Serializable
data class TimelineEvent(
    val order: Int = 0,
    val timeLabel: String,
    val title: String,
    val detail: String = ""
)

@Serializable
data class ChecklistItem(
    val id: String,
    val label: String,
    val checked: Boolean = false
)

@Serializable
data class QuizQuestion(
    val question: String,
    val options: List<String>,
    @SerialName("correct_index")
    val correctIndex: Int,
    val explanation: String = ""
)

@Serializable
sealed class VisualCard {
    @Serializable
    @SerialName("bar_chart")
    data class BarChartCard(
        val title: String,
        val unit: String = "",
        val items: List<BarChartItem>
    ) : VisualCard()

    @Serializable
    @SerialName("timeline")
    data class TimelineCard(
        val title: String,
        val events: List<TimelineEvent>
    ) : VisualCard()

    @Serializable
    @SerialName("checklist")
    data class ChecklistCard(
        val id: String = "checklist",
        val title: String,
        val items: List<ChecklistItem>
    ) : VisualCard()

    @Serializable
    @SerialName("quiz")
    data class QuizCard(
        val title: String,
        val questions: List<QuizQuestion>
    ) : VisualCard()
}

/**
 * Strict, fail-safe parser treating AI-generated card JSON as untrusted input.
 * Returns null on any malformed schema, invalid number, or oversized payload so
 * ChatScreen safely falls back to rendering ordinary Markdown.
 */
object VisualCardParser {

    private const val MAX_JSON_LENGTH = 16_384
    private const val MAX_TITLE_LENGTH = 120
    private const val MAX_ITEMS = 30

    private val strictJson = Json {
        ignoreUnknownKeys = false
        isLenient = false
        coerceInputValues = false
        classDiscriminator = "type"
    }

    private val CARD_BLOCK_REGEX = Regex("```card\\s*\\n([\\s\\S]*?)```", RegexOption.IGNORE_CASE)

    fun extractCardJsonBlocks(markdown: String): List<String> {
        return CARD_BLOCK_REGEX.findAll(markdown)
            .map { it.groupValues[1].trim() }
            .filter { it.isNotEmpty() }
            .toList()
    }

    fun stripCardBlocks(markdown: String): String {
        return CARD_BLOCK_REGEX.replace(markdown, "").trim()
    }

    fun parseAndValidate(rawJson: String?): VisualCard? {
        if (rawJson.isNullOrBlank() || rawJson.length > MAX_JSON_LENGTH) return null
        val card = try {
            strictJson.decodeFromString(VisualCard.serializer(), rawJson)
        } catch (_: Exception) {
            return null
        }
        return if (isValid(card)) normalize(card) else null
    }

    private fun isValid(card: VisualCard): Boolean = when (card) {
        is VisualCard.BarChartCard -> {
            card.title.isNotBlank() &&
                card.title.length <= MAX_TITLE_LENGTH &&
                card.items.isNotEmpty() &&
                card.items.size <= MAX_ITEMS &&
                card.items.all { item ->
                    item.label.isNotBlank() &&
                        item.label.length <= 60 &&
                        item.value.isFinite() &&
                        item.value >= 0.0
                }
        }
        is VisualCard.TimelineCard -> {
            card.title.isNotBlank() &&
                card.title.length <= MAX_TITLE_LENGTH &&
                card.events.isNotEmpty() &&
                card.events.size <= MAX_ITEMS &&
                card.events.all { it.timeLabel.isNotBlank() && it.title.isNotBlank() }
        }
        is VisualCard.ChecklistCard -> {
            card.title.isNotBlank() &&
                card.title.length <= MAX_TITLE_LENGTH &&
                card.items.isNotEmpty() &&
                card.items.size <= MAX_ITEMS &&
                card.items.all { it.id.isNotBlank() && it.label.isNotBlank() }
        }
        is VisualCard.QuizCard -> {
            card.title.isNotBlank() &&
                card.title.length <= MAX_TITLE_LENGTH &&
                card.questions.isNotEmpty() &&
                card.questions.size <= 20 &&
                card.questions.all { q ->
                    q.question.isNotBlank() &&
                        q.options.size in 2..6 &&
                        q.options.all { it.isNotBlank() } &&
                        q.correctIndex in q.options.indices
                }
        }
    }

    private fun normalize(card: VisualCard): VisualCard = when (card) {
        is VisualCard.TimelineCard -> card.copy(
            events = card.events.sortedBy { it.order }
        )
        else -> card
    }

    fun calculateQuizScore(card: VisualCard.QuizCard, selectedAnswers: Map<Int, Int>): Int {
        return card.questions.withIndex().count { (idx, q) ->
            selectedAnswers[idx] == q.correctIndex
        }
    }
}

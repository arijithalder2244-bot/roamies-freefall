package com.roamies.freefall.abilities

import com.roamies.freefall.feature.cards.VisualCard
import com.roamies.freefall.feature.cards.VisualCardParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class VisualCardParserTest {

    @Test
    fun parsesValidBarChartAndRejectsNegativeValues() {
        val good = """{"type":"bar_chart","title":"Reading","unit":"min","items":[{"label":"Mon","value":20},{"label":"Wed","value":57}]}"""
        val parsed = VisualCardParser.parseAndValidate(good) as VisualCard.BarChartCard
        assertEquals(2, parsed.items.size)

        val negative = """{"type":"bar_chart","title":"Bad","items":[{"label":"Mon","value":-5}]}"""
        assertNull(VisualCardParser.parseAndValidate(negative))
    }

    @Test
    fun timelineEventsAreSortedChronologically() {
        val raw = """
            {"type":"timeline","title":"Release","events":[
              {"order":2,"timeLabel":"Day 2","title":"Ship"},
              {"order":1,"timeLabel":"Day 1","title":"Test"}
            ]}
        """.trimIndent()
        val card = VisualCardParser.parseAndValidate(raw) as VisualCard.TimelineCard
        assertEquals("Test", card.events.first().title)
        assertEquals("Ship", card.events.last().title)
    }

    @Test
    fun rejectsMalformedOrOutOfRangeQuizCard() {
        val badIndex = """{"type":"quiz","title":"Q","questions":[{"question":"2+2?","options":["3","4"],"correct_index":5}]}"""
        assertNull(VisualCardParser.parseAndValidate(badIndex))
        assertNull(VisualCardParser.parseAndValidate("{broken"))
    }

    @Test
    fun calculatesQuizScoreAccurately() {
        val raw = """
            {"type":"quiz","title":"Safety","questions":[
              {"question":"Default on uncertainty?","options":["Allow","Deny"],"correct_index":1},
              {"question":"API keys live in?","options":["Keystore","Room"],"correct_index":0}
            ]}
        """.trimIndent()
        val quiz = VisualCardParser.parseAndValidate(raw) as VisualCard.QuizCard
        assertNotNull(quiz)
        assertEquals(2, VisualCardParser.calculateQuizScore(quiz, mapOf(0 to 1, 1 to 0)))
        assertEquals(1, VisualCardParser.calculateQuizScore(quiz, mapOf(0 to 1, 1 to 1)))
    }
}

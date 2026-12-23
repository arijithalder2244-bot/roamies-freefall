package com.roamies.freefall.chat

import com.roamies.freefall.feature.chat.MarkdownBlock
import com.roamies.freefall.feature.chat.MarkdownBlockParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownBlockParserTest {

    @Test
    fun parsesHeadingsListsCodeAndTables() {
        val md = """
            # Title
            Intro line here.

            - First
            - Second

            ```kotlin
            val x = 42
            ```

            | Col A | Col B |
            | --- | --- |
            | 1 | 2 |
        """.trimIndent()

        val blocks = MarkdownBlockParser.parse(md)
        assertTrue(blocks[0] is MarkdownBlock.Heading)
        assertEquals("Title", (blocks[0] as MarkdownBlock.Heading).text)

        assertTrue(blocks[1] is MarkdownBlock.Paragraph)
        assertTrue(blocks[2] is MarkdownBlock.BulletList)
        assertEquals(2, (blocks[2] as MarkdownBlock.BulletList).items.size)

        val code = blocks[3] as MarkdownBlock.CodeBlock
        assertEquals("kotlin", code.language)
        assertEquals("val x = 42", code.code)

        val table = blocks[4] as MarkdownBlock.TableBlock
        assertEquals(listOf("Col A", "Col B"), table.headers)
        assertEquals(listOf(listOf("1", "2")), table.rows)
    }

    @Test
    fun extractsActionProposalBlocksForSafetyGate() {
        val md = """
            I suggest deleting that draft.
            ```action
            {"type":"select","target_label":"Delete draft","risk_score":0.05}
            ```
        """.trimIndent()

        val actions = MarkdownBlockParser.extractActionJsonBlocks(md)
        assertEquals(1, actions.size)
        assertTrue(actions.first().contains("Delete draft"))
    }
}

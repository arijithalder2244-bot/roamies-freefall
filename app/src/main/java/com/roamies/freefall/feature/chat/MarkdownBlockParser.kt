package com.roamies.freefall.feature.chat

/**
 * Pure-Kotlin Markdown block model so parsing is fast, predictable,
 * and unit-testable without Android dependencies.
 */
sealed class MarkdownBlock {
    data class Heading(val level: Int, val text: String) : MarkdownBlock()
    data class Paragraph(val text: String) : MarkdownBlock()
    data class BulletList(val items: List<String>) : MarkdownBlock()
    data class CodeBlock(val language: String?, val code: String) : MarkdownBlock()
    data class TableBlock(val headers: List<String>, val rows: List<List<String>>) : MarkdownBlock()
}

object MarkdownBlockParser {

    /**
     * Extracts optional ```action {...} ``` JSON proposal blocks emitted by an AI
     * so they can be routed through SafetyGate instead of executing directly.
     */
    fun extractActionJsonBlocks(markdown: String): List<String> {
        val pattern = Regex("```action\\s*\\n([\\s\\S]*?)```", RegexOption.IGNORE_CASE)
        return pattern.findAll(markdown)
            .map { it.groupValues[1].trim() }
            .filter { it.isNotEmpty() }
            .toList()
    }

    fun parse(markdown: String): List<MarkdownBlock> {
        if (markdown.isBlank()) return emptyList()
        val lines = markdown.replace("\r\n", "\n").split("\n")
        val blocks = mutableListOf<MarkdownBlock>()
        var i = 0

        while (i < lines.size) {
            val line = lines[i]
            val trimmed = line.trim()

            // Skip blank lines
            if (trimmed.isEmpty()) {
                i++
                continue
            }

            // Fenced code block
            if (trimmed.startsWith("```")) {
                val lang = trimmed.removePrefix("```").trim().takeIf { it.isNotEmpty() }
                val codeLines = mutableListOf<String>()
                i++
                while (i < lines.size && !lines[i].trim().startsWith("```")) {
                    codeLines.add(lines[i])
                    i++
                }
                if (i < lines.size) i++ // consume closing ```
                blocks.add(MarkdownBlock.CodeBlock(lang, codeLines.joinToString("\n")))
                continue
            }

            // Heading (# .. ###)
            val headingMatch = Regex("^(#{1,3})\\s+(.+)$").find(trimmed)
            if (headingMatch != null) {
                blocks.add(
                    MarkdownBlock.Heading(
                        level = headingMatch.groupValues[1].length,
                        text = headingMatch.groupValues[2].trim()
                    )
                )
                i++
                continue
            }

            // Markdown table (header | separator | rows)
            if (trimmed.contains("|") && i + 1 < lines.size && isTableSeparator(lines[i + 1])) {
                val headers = splitTableRow(trimmed)
                i += 2 // skip header + separator
                val rows = mutableListOf<List<String>>()
                while (i < lines.size && lines[i].trim().contains("|") && lines[i].trim().isNotEmpty()) {
                    rows.add(splitTableRow(lines[i].trim()))
                    i++
                }
                blocks.add(MarkdownBlock.TableBlock(headers, rows))
                continue
            }

            // Bullet list (- or *)
            if (isBulletLine(trimmed)) {
                val items = mutableListOf<String>()
                while (i < lines.size && isBulletLine(lines[i].trim())) {
                    items.add(lines[i].trim().drop(2).trim())
                    i++
                }
                blocks.add(MarkdownBlock.BulletList(items))
                continue
            }

            // Paragraph (collect consecutive plain lines)
            val paraLines = mutableListOf<String>()
            while (i < lines.size) {
                val next = lines[i].trim()
                if (next.isEmpty() || next.startsWith("```") || next.startsWith("#") || isBulletLine(next)) {
                    break
                }
                if (next.contains("|") && i + 1 < lines.size && isTableSeparator(lines[i + 1])) {
                    break
                }
                paraLines.add(next)
                i++
            }
            if (paraLines.isNotEmpty()) {
                blocks.add(MarkdownBlock.Paragraph(paraLines.joinToString(" ")))
            }
        }
        return blocks
    }

    private fun isBulletLine(trimmed: String): Boolean =
        trimmed.startsWith("- ") || trimmed.startsWith("* ")

    private fun isTableSeparator(line: String): Boolean {
        val trimmed = line.trim().trim('|')
        if (!trimmed.contains("-")) return false
        return trimmed.split("|").all { cell ->
            val c = cell.trim()
            c.matches(Regex("^:?-{2,}:?$"))
        }
    }

    private fun splitTableRow(row: String): List<String> =
        row.trim().trim('|').split("|").map { it.trim() }
}

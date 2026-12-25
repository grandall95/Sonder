package com.example.data.markdown

/**
 * Zero-dependency, pure-Kotlin Markdown AST parser shared across live Jetpack Compose
 * chat bubbles and Canvas-based PDF report exports so formatting stays identical everywhere.
 *
 * Supports:
 * - Block nodes: headings (# .. ######), paragraphs, unordered lists (-, *, +),
 *   ordered lists (1., 2., ...), blockquotes (>), fenced code blocks (```), horizontal rules (---, ***, ___).
 * - Inline spans: plain text, **bold**, *italic* / _italic_, ***bold italic***,
 *   `inline code`, and [links](https://...) (plus bare https:// / http:// URLs).
 *
 * Resilient to partial/unclosed delimiters during live AI streaming replies.
 */
sealed interface MarkdownBlock {
    data class Heading(val level: Int, val inlines: List<MarkdownInline>) : MarkdownBlock
    data class Paragraph(val inlines: List<MarkdownInline>) : MarkdownBlock
    data class UnorderedList(val items: List<List<MarkdownInline>>) : MarkdownBlock
    data class OrderedList(val items: List<OrderedListItem>) : MarkdownBlock
    data class Blockquote(val blocks: List<MarkdownBlock>) : MarkdownBlock
    data class CodeBlock(val language: String, val code: String) : MarkdownBlock
    data object HorizontalRule : MarkdownBlock
}

data class OrderedListItem(
    val number: Int,
    val inlines: List<MarkdownInline>
)

sealed interface MarkdownInline {
    data class Text(val value: String) : MarkdownInline
    data class Bold(val children: List<MarkdownInline>) : MarkdownInline
    data class Italic(val children: List<MarkdownInline>) : MarkdownInline
    data class BoldItalic(val children: List<MarkdownInline>) : MarkdownInline
    data class InlineCode(val code: String) : MarkdownInline
    data class Link(val label: List<MarkdownInline>, val url: String) : MarkdownInline
}

object MarkdownParser {

    private val headingRegex = Regex("""^(#{1,6})\s+(.*)$""")
    private val hrRegex = Regex("""^(\s*([-*_])\s*){3,}$""")
    private val unorderedItemRegex = Regex("""^\s*[-*+]\s+(.*)$""")
    private val orderedItemRegex = Regex("""^\s*(\d+)[.)]\s+(.*)$""")
    private val blockquoteRegex = Regex("""^\s*>\s?(.*)$""")
    private val fencedCodeOpenRegex = Regex("""^\s*```([^`\s]*)\s*$""")
    private val fencedCodeCloseRegex = Regex("""^\s*```\s*$""")
    private val bareUrlRegex = Regex("""^https?://[^\s<>()]+""")

    fun isSafeWebUrl(raw: String): Boolean {
        val trimmed = raw.trim().lowercase()
        return trimmed.startsWith("https://") || trimmed.startsWith("http://")
    }

    fun parse(markdown: String): List<MarkdownBlock> {
        val normalized = markdown.replace("\r\n", "\n").replace("\r", "\n")
        if (normalized.isBlank()) return emptyList()

        val lines = normalized.split("\n")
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

            // Fenced code block (handles unclosed fence gracefully for streaming)
            val fenceOpen = fencedCodeOpenRegex.matchEntire(line)
            if (fenceOpen != null) {
                val lang = fenceOpen.groupValues[1]
                i++
                val codeLines = mutableListOf<String>()
                while (i < lines.size && !fencedCodeCloseRegex.matches(lines[i])) {
                    codeLines.add(lines[i])
                    i++
                }
                if (i < lines.size && fencedCodeCloseRegex.matches(lines[i])) {
                    i++
                }
                blocks.add(MarkdownBlock.CodeBlock(language = lang, code = codeLines.joinToString("\n")))
                continue
            }

            // Heading
            val headingMatch = headingRegex.matchEntire(trimmed)
            if (headingMatch != null) {
                val level = headingMatch.groupValues[1].length.coerceIn(1, 6)
                val text = headingMatch.groupValues[2].trim().trimEnd('#').trim()
                blocks.add(MarkdownBlock.Heading(level = level, inlines = parseInlines(text)))
                i++
                continue
            }

            // Horizontal rule
            if (hrRegex.matches(line)) {
                blocks.add(MarkdownBlock.HorizontalRule)
                i++
                continue
            }

            // Blockquote (group contiguous > lines and parse recursively)
            if (blockquoteRegex.matches(line)) {
                val quotedLines = mutableListOf<String>()
                while (i < lines.size) {
                    val m = blockquoteRegex.matchEntire(lines[i]) ?: break
                    quotedLines.add(m.groupValues[1])
                    i++
                }
                val inner = parse(quotedLines.joinToString("\n"))
                if (inner.isNotEmpty()) {
                    blocks.add(MarkdownBlock.Blockquote(inner))
                }
                continue
            }

            // Unordered list
            if (unorderedItemRegex.matches(line)) {
                val items = mutableListOf<List<MarkdownInline>>()
                while (i < lines.size) {
                    val itemMatch = unorderedItemRegex.matchEntire(lines[i]) ?: break
                    val itemBuffer = StringBuilder(itemMatch.groupValues[1].trim())
                    i++
                    // Absorb soft-wrapped continuation lines indented or plain non-block text
                    while (i < lines.size) {
                        val next = lines[i]
                        if (next.isBlank() || isBlockStarter(next)) break
                        itemBuffer.append(' ').append(next.trim())
                        i++
                    }
                    items.add(parseInlines(itemBuffer.toString()))
                }
                blocks.add(MarkdownBlock.UnorderedList(items))
                continue
            }

            // Ordered list
            if (orderedItemRegex.matches(line)) {
                val items = mutableListOf<OrderedListItem>()
                while (i < lines.size) {
                    val itemMatch = orderedItemRegex.matchEntire(lines[i]) ?: break
                    val num = itemMatch.groupValues[1].toIntOrNull() ?: (items.size + 1)
                    val itemBuffer = StringBuilder(itemMatch.groupValues[2].trim())
                    i++
                    while (i < lines.size) {
                        val next = lines[i]
                        if (next.isBlank() || isBlockStarter(next)) break
                        itemBuffer.append(' ').append(next.trim())
                        i++
                    }
                    items.add(OrderedListItem(number = num, inlines = parseInlines(itemBuffer.toString())))
                }
                blocks.add(MarkdownBlock.OrderedList(items))
                continue
            }

            // Paragraph (collect consecutive non-blank, non-block lines)
            val paragraphLines = mutableListOf<String>()
            while (i < lines.size) {
                val cur = lines[i]
                if (cur.isBlank()) break
                if (paragraphLines.isNotEmpty() && isBlockStarter(cur)) break
                paragraphLines.add(cur.trim())
                i++
            }
            if (paragraphLines.isNotEmpty()) {
                blocks.add(MarkdownBlock.Paragraph(parseInlines(paragraphLines.joinToString("\n"))))
            }
        }

        return blocks
    }

    private fun isBlockStarter(line: String): Boolean {
        val trimmed = line.trim()
        return fencedCodeOpenRegex.matches(line) ||
            headingRegex.matches(trimmed) ||
            hrRegex.matches(line) ||
            blockquoteRegex.matches(line) ||
            unorderedItemRegex.matches(line) ||
            orderedItemRegex.matches(line)
    }

    fun parseInlines(input: String): List<MarkdownInline> {
        if (input.isEmpty()) return emptyList()
        val result = mutableListOf<MarkdownInline>()
        val buffer = StringBuilder()
        var idx = 0

        fun flushBuffer() {
            if (buffer.isNotEmpty()) {
                result.add(MarkdownInline.Text(buffer.toString()))
                buffer.setLength(0)
            }
        }

        while (idx < input.length) {
            val ch = input[idx]

            // Backslash escape for Markdown punctuation
            if (ch == '\\' && idx + 1 < input.length && input[idx + 1] in "\\`*_[]()#>+-!.") {
                buffer.append(input[idx + 1])
                idx += 2
                continue
            }

            // Inline code: `code`
            if (ch == '`') {
                val end = input.indexOf('`', idx + 1)
                if (end > idx + 1) {
                    flushBuffer()
                    result.add(MarkdownInline.InlineCode(input.substring(idx + 1, end)))
                    idx = end + 1
                    continue
                } else {
                    buffer.append(ch)
                    idx++
                    continue
                }
            }

            // Markdown link: [label](url)
            if (ch == '[') {
                val closeBracket = findMatchingBracket(input, idx)
                if (closeBracket != -1 && closeBracket + 1 < input.length && input[closeBracket + 1] == '(') {
                    val closeParen = input.indexOf(')', closeBracket + 2)
                    if (closeParen != -1) {
                        val labelRaw = input.substring(idx + 1, closeBracket)
                        val urlRaw = input.substring(closeBracket + 2, closeParen).trim()
                        if (isSafeWebUrl(urlRaw)) {
                            flushBuffer()
                            result.add(MarkdownInline.Link(parseInlines(labelRaw), urlRaw))
                            idx = closeParen + 1
                            continue
                        }
                    }
                }
                buffer.append(ch)
                idx++
                continue
            }

            // Bare URL auto-link
            if (ch == 'h' && (input.startsWith("https://", idx) || input.startsWith("http://", idx))) {
                val prevOk = idx == 0 || !input[idx - 1].isLetterOrDigit()
                if (prevOk) {
                    val match = bareUrlRegex.find(input.substring(idx))
                    if (match != null) {
                        var url = match.value
                        // Trim trailing sentence punctuation commonly outside URLs
                        while (url.isNotEmpty() && url.last() in ".,;:!?") {
                            url = url.dropLast(1)
                        }
                        if (isSafeWebUrl(url)) {
                            flushBuffer()
                            result.add(MarkdownInline.Link(listOf(MarkdownInline.Text(url)), url))
                            idx += url.length
                            continue
                        }
                    }
                }
            }

            // Strong + Emphasis: ***text*** or ___text___
            if (matchesDelimiterAt(input, idx, "***") || matchesDelimiterAt(input, idx, "___")) {
                val delim = input.substring(idx, idx + 3)
                val close = findClosingDelimiter(input, idx + 3, delim)
                if (close > idx + 3) {
                    flushBuffer()
                    val inner = input.substring(idx + 3, close)
                    result.add(MarkdownInline.BoldItalic(parseInlines(inner)))
                    idx = close + 3
                    continue
                }
            }

            // Strong: **text** or __text__
            if (matchesDelimiterAt(input, idx, "**") || matchesDelimiterAt(input, idx, "__")) {
                val delim = input.substring(idx, idx + 2)
                val close = findClosingDelimiter(input, idx + 2, delim)
                if (close > idx + 2) {
                    flushBuffer()
                    val inner = input.substring(idx + 2, close)
                    result.add(MarkdownInline.Bold(parseInlines(inner)))
                    idx = close + 2
                    continue
                }
            }

            // Emphasis: *text* or _text_ (avoid intra-word underscores like foo_bar_baz)
            if (ch == '*' || ch == '_') {
                val isUnderscore = ch == '_'
                val prevChar = if (idx > 0) input[idx - 1] else ' '
                val nextChar = if (idx + 1 < input.length) input[idx + 1] else ' '
                val canOpen = (!isUnderscore || !prevChar.isLetterOrDigit()) && !nextChar.isWhitespace()
                if (canOpen) {
                    val close = findSingleClosingDelimiter(input, idx + 1, ch, isUnderscore)
                    if (close > idx + 1) {
                        flushBuffer()
                        val inner = input.substring(idx + 1, close)
                        result.add(MarkdownInline.Italic(parseInlines(inner)))
                        idx = close + 1
                        continue
                    }
                }
            }

            buffer.append(ch)
            idx++
        }

        flushBuffer()
        return result
    }

    private fun findMatchingBracket(input: String, openIdx: Int): Int {
        var depth = 0
        var i = openIdx
        while (i < input.length) {
            when (input[i]) {
                '[' -> depth++
                ']' -> {
                    depth--
                    if (depth == 0) return i
                }
                '\n' -> return -1
            }
            i++
        }
        return -1
    }

    private fun matchesDelimiterAt(input: String, idx: Int, delim: String): Boolean {
        if (idx + delim.length > input.length) return false
        for (k in delim.indices) {
            if (input[idx + k] != delim[k]) return false
        }
        val afterIdx = idx + delim.length
        return afterIdx < input.length && !input[afterIdx].isWhitespace()
    }

    private fun findClosingDelimiter(input: String, fromIdx: Int, delim: String): Int {
        var i = fromIdx
        while (i <= input.length - delim.length) {
            if (input[i] == '`') {
                val endCode = input.indexOf('`', i + 1)
                if (endCode != -1) {
                    i = endCode + 1
                    continue
                }
            }
            if (input.startsWith(delim, i) && i > fromIdx && !input[i - 1].isWhitespace()) {
                return i
            }
            i++
        }
        return -1
    }

    private fun findSingleClosingDelimiter(
        input: String,
        fromIdx: Int,
        delim: Char,
        requireWordBoundary: Boolean
    ): Int {
        var i = fromIdx
        while (i < input.length) {
            val ch = input[i]
            if (ch == '`') {
                val endCode = input.indexOf('`', i + 1)
                if (endCode != -1) {
                    i = endCode + 1
                    continue
                }
            }
            if (ch == delim) {
                val prev = input[i - 1]
                val next = if (i + 1 < input.length) input[i + 1] else ' '
                val doubled = (i + 1 < input.length && input[i + 1] == delim) || input[i - 1] == delim
                val boundaryOk = !requireWordBoundary || !next.isLetterOrDigit()
                if (!doubled && !prev.isWhitespace() && boundaryOk) {
                    return i
                }
            }
            i++
        }
        return -1
    }

    /** Flatten inline spans to plain readable text (useful for summaries/tests). */
    fun toPlainText(inlines: List<MarkdownInline>): String = buildString {
        inlines.forEach { span ->
            when (span) {
                is MarkdownInline.Text -> append(span.value)
                is MarkdownInline.Bold -> append(toPlainText(span.children))
                is MarkdownInline.Italic -> append(toPlainText(span.children))
                is MarkdownInline.BoldItalic -> append(toPlainText(span.children))
                is MarkdownInline.InlineCode -> append(span.code)
                is MarkdownInline.Link -> append(toPlainText(span.label))
            }
        }
    }

    /** Flatten full Markdown text into clean, readable plain text for list/card previews. */
    fun plainTextPreview(markdown: String): String {
        val blocks = parse(markdown)
        if (blocks.isEmpty()) return markdown.trim()
        return blocks.mapNotNull { block ->
            when (block) {
                is MarkdownBlock.Heading -> toPlainText(block.inlines).trim()
                is MarkdownBlock.Paragraph -> toPlainText(block.inlines).trim()
                is MarkdownBlock.UnorderedList -> block.items.joinToString(" · ") { toPlainText(it).trim() }
                is MarkdownBlock.OrderedList -> block.items.joinToString(" · ") { "${it.number}. ${toPlainText(it.inlines).trim()}" }
                is MarkdownBlock.Blockquote -> block.blocks.joinToString(" ") { inner ->
                    when (inner) {
                        is MarkdownBlock.Heading -> toPlainText(inner.inlines).trim()
                        is MarkdownBlock.Paragraph -> toPlainText(inner.inlines).trim()
                        is MarkdownBlock.UnorderedList -> inner.items.joinToString(" · ") { toPlainText(it).trim() }
                        is MarkdownBlock.OrderedList -> inner.items.joinToString(" · ") { "${it.number}. ${toPlainText(it.inlines).trim()}" }
                        is MarkdownBlock.Blockquote -> ""
                        is MarkdownBlock.CodeBlock -> inner.code.trim()
                        MarkdownBlock.HorizontalRule -> ""
                    }
                }.trim()
                is MarkdownBlock.CodeBlock -> block.code.replace("\n", " ").trim()
                MarkdownBlock.HorizontalRule -> null
            }?.takeIf { it.isNotBlank() }
        }.joinToString(" ").replace(Regex("""\s+"""), " ").trim()
    }
}

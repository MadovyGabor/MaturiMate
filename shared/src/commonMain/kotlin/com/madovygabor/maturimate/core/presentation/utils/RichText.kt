package com.madovygabor.maturimate.core.presentation.utils

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

// The text format of the content (tools/content-pipeline/README.md): `**bold**`, `*italic*`,
// paragraphs separated by a blank line, and in lessons lists (`- item` / `1. item`, one item per line).
// Gap markers `[[n]]` belong to the tasks.

private val PARAGRAPH_BREAK = Regex("""\n[ \t]*\n+""")

private fun String.normalizeLineEndings(): String = replace("\r\n", "\n").replace("\r", "\n")

/** The text of the content as styled text: `**bold**` and `*italic*` become spans, the markers disappear. */
fun richText(
    text: String,
    bold: SpanStyle = SpanStyle(fontWeight = FontWeight.Bold),
    italic: SpanStyle = SpanStyle(fontStyle = FontStyle.Italic),
): AnnotatedString = buildAnnotatedString {
    appendRich(text.normalizeLineEndings(), bold, italic)
}

private fun AnnotatedString.Builder.appendRich(text: String, bold: SpanStyle, italic: SpanStyle) {
    var i = 0
    while (i < text.length) {
        when {
            text.startsWith("***", i) -> {
                val end = text.indexOf("***", i + 3)
                if (end > i + 3) {
                    withStyle(bold) { withStyle(italic) { appendRich(text.substring(i + 3, end), bold, italic) } }
                    i = end + 3
                } else {
                    append("***")
                    i += 3
                }
            }
            text.startsWith("**", i) -> {
                val end = text.indexOf("**", i + 2)
                if (end > i + 2) {
                    withStyle(bold) { appendRich(text.substring(i + 2, end), bold, italic) }
                    i = end + 2
                } else {
                    // Never fall back to single '*' for an unclosed "**" opener.
                    append("**")
                    i += 2
                }
            }
            text[i] == '*' -> {
                val end = findSingleStarClose(text, i + 1)
                if (end > i + 1) {
                    withStyle(italic) { appendRich(text.substring(i + 1, end), bold, italic) }
                    i = end + 1
                } else {
                    append('*')
                    i++
                }
            }
            else -> {
                val next = text.indexOf('*', i).let { if (it < 0) text.length else it }
                append(text, i, next)
                i = next
            }
        }
    }
}

private fun findSingleStarClose(text: String, start: Int): Int {
    var j = start
    while (j < text.length) {
        if (text[j] == '*') {
            if (j + 1 < text.length && text[j + 1] == '*') {
                val boldClose = text.indexOf("**", j + 2)
                if (boldClose >= 0) {
                    j = boldClose + 2
                    continue
                }
                return -1
            }
            return j
        }
        j++
    }
    return -1
}

/** A piece of the text of a gap task: some text, or the gap with the number written in `[[n]]`. */
sealed interface TextPart {
    data class Text(val text: String) : TextPart
    data class Gap(val number: Int) : TextPart
}

private val GAP = Regex("""\[\[(\d+)]]""")

/** Splits the text of a gap task at its `[[n]]` markers, in reading order. */
fun splitGaps(text: String): List<TextPart> = buildList {
    var last = 0
    for (match in GAP.findAll(text)) {
        val number = match.groupValues[1].toIntOrNull() ?: continue
        if (match.range.first > last) add(TextPart.Text(text.substring(last, match.range.first)))
        add(TextPart.Gap(number))
        last = match.range.last + 1
    }
    if (last < text.length) add(TextPart.Text(text.substring(last)))
}

// A single digit: lists are short, and a line like "1848. március…" or "19. ének" is no list item.
private val LIST_MARKER = Regex("""(?m)^(-|\d\.)\s+""")

/** A text as plain words, for a line in a list: the markers are removed and a `[[n]]` gap becomes an ellipsis. */
fun plainText(text: String): String =
    text.normalizeLineEndings().replace(GAP, "…").replace(LIST_MARKER, "").replace("*", "").replace(Regex("""\s+"""), " ").trim()

/** The words of a text without the markers, for the reading time. */
fun wordCount(text: String): Int =
    text.normalizeLineEndings().replace(LIST_MARKER, "").replace("*", "").split(Regex("""\s+""")).count { it.isNotBlank() }

/** A block of a lesson text: a paragraph, or a list whose items are written one per line (`- ` or `1. `). */
sealed interface TextBlock {
    data class Paragraph(val text: String) : TextBlock
    data class Bullets(val items: List<String>) : TextBlock
    data class Numbered(val items: List<String>) : TextBlock
}

private val BULLET_LINE = Regex("""^-\s+(.+)$""")
private val NUMBERED_LINE = Regex("""^(\d+)\.\s+(.+)$""")

private enum class LineKind { PROSE, BULLET, NUMBERED }

/**
 * Splits a text at its blank lines into blocks. A block whose lines all start with `- ` is a bulleted list, one whose
 * lines are numbered `1.`, `2.`, `3.`… a numbered list. A numbered line counts as an item only when it continues a
 * run that starts at `1.` and counts up by one; otherwise it stays normal text ("1848. március…", "19. ének").
 * Transitions between prose lines and a single list kind are split into separate blocks, while blocks that directly mix
 * bullets and numbered items remain plain text paragraphs.
 */
fun textBlocks(text: String): List<TextBlock> = buildList {
    val paragraphs = text.normalizeLineEndings().split(PARAGRAPH_BREAK).filter { it.isNotBlank() }
    for (paragraph in paragraphs) {
        val lines = paragraph.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) continue
        var hasBullet = false
        var hasNumbered = false
        var run = 0
        val tagged = lines.map { line ->
            val bullet = BULLET_LINE.matchEntire(line)?.groupValues?.get(1)
            if (bullet != null) {
                hasBullet = true
                return@map LineKind.BULLET to bullet
            }
            val numbered = NUMBERED_LINE.matchEntire(line)
            val number = numbered?.groupValues?.get(1)?.toIntOrNull()
            if (numbered != null && number == run + 1) {
                run = number
                hasNumbered = true
                return@map LineKind.NUMBERED to numbered.groupValues[2]
            }
            run = 0
            LineKind.PROSE to line
        }
        if (hasBullet && hasNumbered) {
            add(TextBlock.Paragraph(lines.joinToString("\n")))
            continue
        }
        var index = 0
        while (index < tagged.size) {
            val kind = tagged[index].first
            var end = index + 1
            while (end < tagged.size && tagged[end].first == kind) end++
            val slice = tagged.subList(index, end).map { it.second }
            add(
                when (kind) {
                    LineKind.PROSE -> TextBlock.Paragraph(slice.joinToString("\n"))
                    LineKind.BULLET -> TextBlock.Bullets(slice)
                    LineKind.NUMBERED -> TextBlock.Numbered(slice)
                }
            )
            index = end
        }
    }
}

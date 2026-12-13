package com.myhealth.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myhealth.app.ui.theme.HealthColors

sealed interface MarkdownBlock {
    data class Heading(val level: Int, val text: String) : MarkdownBlock
    data class BulletItem(val text: String) : MarkdownBlock
    data class NumberedItem(val marker: String, val text: String) : MarkdownBlock
    data class Paragraph(val text: String) : MarkdownBlock
}

enum class InlineStyle { NORMAL, BOLD, ITALIC, CODE }

data class InlineSpan(val text: String, val style: InlineStyle)

private val headingRegex = Regex("^(#{1,6})\\s+(.*)$")
private val bulletRegex = Regex("^\\s*[-*•]\\s+(.*)$")
private val numberedRegex = Regex("^\\s*(\\d+[.)])\\s+(.*)$")

fun parseMarkdownBlocks(raw: String): List<MarkdownBlock> {
    val blocks = mutableListOf<MarkdownBlock>()
    val paragraphLines = mutableListOf<String>()

    fun flushParagraph() {
        if (paragraphLines.isNotEmpty()) {
            blocks.add(MarkdownBlock.Paragraph(paragraphLines.joinToString("\n")))
            paragraphLines.clear()
        }
    }

    for (rawLine in raw.lines()) {
        val line = rawLine.trimEnd()
        if (line.isBlank()) {
            flushParagraph()
            continue
        }
        val headingMatch = headingRegex.matchEntire(line.trimStart())
        if (headingMatch != null) {
            flushParagraph()
            blocks.add(MarkdownBlock.Heading(headingMatch.groupValues[1].length, headingMatch.groupValues[2].trim()))
            continue
        }
        val bulletMatch = bulletRegex.matchEntire(line)
        if (bulletMatch != null) {
            flushParagraph()
            blocks.add(MarkdownBlock.BulletItem(bulletMatch.groupValues[1].trim()))
            continue
        }
        val numberedMatch = numberedRegex.matchEntire(line)
        if (numberedMatch != null) {
            flushParagraph()
            blocks.add(MarkdownBlock.NumberedItem(numberedMatch.groupValues[1], numberedMatch.groupValues[2].trim()))
            continue
        }
        paragraphLines.add(line)
    }
    flushParagraph()
    return blocks
}

fun parseInlineMarkdown(text: String): List<InlineSpan> {
    val spans = mutableListOf<InlineSpan>()
    val normalBuf = StringBuilder()
    var i = 0

    fun flushNormal() {
        if (normalBuf.isNotEmpty()) {
            spans.add(InlineSpan(normalBuf.toString(), InlineStyle.NORMAL))
            normalBuf.clear()
        }
    }

    while (i < text.length) {
        if (text.startsWith("**", i) || text.startsWith("__", i)) {
            val delim = text.substring(i, i + 2)
            val end = text.indexOf(delim, i + 2)
            if (end > i + 2) {
                flushNormal()
                spans.add(InlineSpan(text.substring(i + 2, end), InlineStyle.BOLD))
                i = end + 2
                continue
            }
        }
        if (text[i] == '`') {
            val end = text.indexOf('`', i + 1)
            if (end > i + 1) {
                flushNormal()
                spans.add(InlineSpan(text.substring(i + 1, end), InlineStyle.CODE))
                i = end + 1
                continue
            }
        }
        if (text[i] == '*') {
            val end = text.indexOf('*', i + 1)
            if (end > i + 1) {
                flushNormal()
                spans.add(InlineSpan(text.substring(i + 1, end), InlineStyle.ITALIC))
                i = end + 1
                continue
            }
        }
        normalBuf.append(text[i])
        i++
    }
    flushNormal()
    return spans
}

private fun buildInlineAnnotatedString(text: String): AnnotatedString = buildAnnotatedString {
    for (span in parseInlineMarkdown(text)) {
        when (span.style) {
            InlineStyle.NORMAL -> append(span.text)
            InlineStyle.BOLD -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(span.text) }
            InlineStyle.ITALIC -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(span.text) }
            InlineStyle.CODE -> withStyle(
                SpanStyle(
                    fontFamily = FontFamily.Monospace,
                    background = HealthColors.VitalsCapsule
                )
            ) { append(span.text) }
        }
    }
}

@Composable
fun MarkdownText(
    markdown: String,
    color: Color = HealthColors.TextPrimary,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    modifier: Modifier = Modifier
) {
    val blocks = parseMarkdownBlocks(markdown)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        blocks.forEach { block ->
            when (block) {
                is MarkdownBlock.Heading -> {
                    val fontSize = if (block.level <= 2) 17.sp else 15.sp
                    Text(
                        text = buildInlineAnnotatedString(block.text),
                        style = style.copy(fontSize = fontSize, fontWeight = FontWeight.Bold),
                        color = HealthColors.TextPrimary
                    )
                }
                is MarkdownBlock.BulletItem -> {
                    Row {
                        Text(
                            text = "•",
                            style = style.copy(fontWeight = FontWeight.Bold),
                            color = HealthColors.Blue,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = buildInlineAnnotatedString(block.text),
                            style = style,
                            color = color,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                is MarkdownBlock.NumberedItem -> {
                    Row {
                        Text(
                            text = block.marker,
                            style = style.copy(fontWeight = FontWeight.SemiBold),
                            color = HealthColors.Blue,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = buildInlineAnnotatedString(block.text),
                            style = style,
                            color = color,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                is MarkdownBlock.Paragraph -> {
                    Text(
                        text = buildInlineAnnotatedString(block.text),
                        style = style,
                        color = color
                    )
                }
            }
        }
    }
}

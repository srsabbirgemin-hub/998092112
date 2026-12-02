package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CodeBackgroundDark
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay

private sealed interface MarkdownSegment {
    data class Prose(val text: String) : MarkdownSegment
    data class CodeBlock(val language: String, val code: String) : MarkdownSegment
}

@Composable
fun MarkdownMessageView(
    content: String,
    textColor: Color,
    copyLabel: String,
    copiedLabel: String,
    modifier: Modifier = Modifier,
    previewLabel: String = "Preview",
    onPreviewHtml: ((String) -> Unit)? = null
) {
    val segments = remember(content) { parseMarkdownSegments(content) }

    SelectionContainer(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            segments.forEach { segment ->
                when (segment) {
                    is MarkdownSegment.Prose -> {
                        ProseBlock(
                            markdown = segment.text,
                            textColor = textColor,
                            inlineCodeBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                            accentColor = MaterialTheme.colorScheme.primary
                        )
                    }
                    is MarkdownSegment.CodeBlock -> {
                        HighlightedCodeCard(
                            language = segment.language,
                            code = segment.code,
                            copyLabel = copyLabel,
                            copiedLabel = copiedLabel,
                            previewLabel = previewLabel,
                            onPreviewHtml = onPreviewHtml
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProseBlock(
    markdown: String,
    textColor: Color,
    inlineCodeBg: Color,
    accentColor: Color
) {
    val lines = markdown.lines()
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        lines.forEach { rawLine ->
            val trimmed = rawLine.trimStart()
            when {
                trimmed.startsWith("### ") -> {
                    Text(
                        text = buildInlineAnnotated(trimmed.removePrefix("### "), inlineCodeBg, accentColor),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = textColor,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                trimmed.startsWith("## ") -> {
                    Text(
                        text = buildInlineAnnotated(trimmed.removePrefix("## "), inlineCodeBg, accentColor),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = textColor,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                trimmed.startsWith("# ") -> {
                    Text(
                        text = buildInlineAnnotated(trimmed.removePrefix("# "), inlineCodeBg, accentColor),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = textColor,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                trimmed.startsWith("> ") -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(20.dp)
                                .background(accentColor, RoundedCornerShape(2.dp))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = buildInlineAnnotated(trimmed.removePrefix("> "), inlineCodeBg, accentColor),
                            style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                            color = textColor.copy(alpha = 0.85f)
                        )
                    }
                }
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "•",
                            color = accentColor,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = buildInlineAnnotated(trimmed.drop(2), inlineCodeBg, accentColor),
                            style = MaterialTheme.typography.bodyLarge,
                            color = textColor
                        )
                    }
                }
                trimmed.isEmpty() -> {
                    Spacer(modifier = Modifier.height(2.dp))
                }
                else -> {
                    Text(
                        text = buildInlineAnnotated(rawLine, inlineCodeBg, accentColor),
                        style = MaterialTheme.typography.bodyLarge,
                        color = textColor
                    )
                }
            }
        }
    }
}

@Composable
private fun HighlightedCodeCard(
    language: String,
    code: String,
    copyLabel: String,
    copiedLabel: String,
    previewLabel: String,
    onPreviewHtml: ((String) -> Unit)?
) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    val isPreviewableHtml = remember(language, code) {
        language.lowercase() in setOf("html", "htm", "svg") ||
            code.trimStart().startsWith("<!DOCTYPE html", ignoreCase = true) ||
            code.trimStart().startsWith("<html", ignoreCase = true)
    }

    LaunchedEffect(copied) {
        if (copied) {
            delay(2000)
            copied = false
        }
    }

    val highlighted = remember(code, language) {
        highlightSyntax(code, language)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CodeBackgroundDark,
        border = BorderStroke(1.dp, Color(0xFF1F2D42)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF131D2E))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = language.ifBlank { "code" }.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color(0xFF38BDF8)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isPreviewableHtml && onPreviewHtml != null) {
                        TextButton(
                            onClick = { onPreviewHtml(code) },
                            modifier = Modifier.testTag("preview_html_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PlayArrow,
                                contentDescription = previewLabel,
                                tint = Color(0xFF34D399),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = previewLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF34D399)
                            )
                        }
                    }

                    TextButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(code))
                            copied = true
                        },
                        modifier = Modifier.testTag("copy_code_button")
                    ) {
                        Icon(
                            imageVector = if (copied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                            contentDescription = copyLabel,
                            tint = if (copied) Color(0xFF34D399) else Color(0xFFCBD5E1),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (copied) copiedLabel else copyLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (copied) Color(0xFF34D399) else Color(0xFFCBD5E1)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(12.dp)
            ) {
                Text(
                    text = highlighted,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.5.sp,
                        lineHeight = 19.sp
                    ),
                    color = Color(0xFFE2E8F0)
                )
            }
        }
    }
}

private fun parseMarkdownSegments(input: String): List<MarkdownSegment> {
    val result = mutableListOf<MarkdownSegment>()
    val fenceRegex = Regex("```([a-zA-Z0-9_+\\-#.]*)\\n?([\\s\\S]*?)```")
    var lastIndex = 0
    for (match in fenceRegex.findAll(input)) {
        if (match.range.first > lastIndex) {
            val prose = input.substring(lastIndex, match.range.first).trim()
            if (prose.isNotEmpty()) result.add(MarkdownSegment.Prose(prose))
        }
        val lang = match.groupValues[1].trim()
        val code = match.groupValues[2].trimEnd()
        result.add(MarkdownSegment.CodeBlock(lang, code))
        lastIndex = match.range.last + 1
    }
    if (lastIndex < input.length) {
        val tail = input.substring(lastIndex).trim()
        if (tail.isNotEmpty()) {
            // Handle unclosed streaming code fence gracefully
            val openFenceIndex = tail.indexOf("```")
            if (openFenceIndex >= 0) {
                val beforeFence = tail.substring(0, openFenceIndex).trim()
                if (beforeFence.isNotEmpty()) result.add(MarkdownSegment.Prose(beforeFence))
                val fenceBody = tail.substring(openFenceIndex + 3)
                val firstNewline = fenceBody.indexOf('\n')
                if (firstNewline >= 0) {
                    val lang = fenceBody.substring(0, firstNewline).trim()
                    val code = fenceBody.substring(firstNewline + 1)
                    result.add(MarkdownSegment.CodeBlock(lang, code))
                } else {
                    result.add(MarkdownSegment.CodeBlock(fenceBody.trim(), ""))
                }
            } else {
                result.add(MarkdownSegment.Prose(tail))
            }
        }
    }
    if (result.isEmpty() && input.isNotBlank()) {
        result.add(MarkdownSegment.Prose(input))
    }
    return result
}

private fun buildInlineAnnotated(
    text: String,
    inlineCodeBg: Color,
    accentColor: Color
): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < text.length) {
        when {
            text.startsWith("**", i) -> {
                val end = text.indexOf("**", i + 2)
                if (end != -1) {
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                    append(text.substring(i + 2, end))
                    pop()
                    i = end + 2
                } else {
                    append(text[i])
                    i++
                }
            }
            text[i] == '`' -> {
                val end = text.indexOf('`', i + 1)
                if (end != -1) {
                    pushStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            background = inlineCodeBg,
                            color = accentColor,
                            fontSize = 13.5.sp
                        )
                    )
                    append(" ${text.substring(i + 1, end)} ")
                    pop()
                    i = end + 1
                } else {
                    append(text[i])
                    i++
                }
            }
            text[i] == '*' && (i + 1 < text.length && text[i + 1] != ' ') -> {
                val end = text.indexOf('*', i + 1)
                if (end != -1) {
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    append(text.substring(i + 1, end))
                    pop()
                    i = end + 1
                } else {
                    append(text[i])
                    i++
                }
            }
            else -> {
                append(text[i])
                i++
            }
        }
    }
}

private fun highlightSyntax(code: String, language: String): AnnotatedString {
    val keywords = setOf(
        "fun", "val", "var", "class", "object", "interface", "return", "if", "else", "for",
        "while", "when", "import", "package", "def", "lambda", "async", "await", "function",
        "const", "let", "export", "default", "from", "try", "catch", "finally", "throw",
        "new", "echo", "public", "private", "protected", "static", "true", "false", "null",
        "None", "True", "False", "SELECT", "FROM", "WHERE", "INSERT", "UPDATE", "DELETE"
    )

    val keywordColor = Color(0xFF38BDF8)
    val stringColor = Color(0xFF34D399)
    val commentColor = Color(0xFF64748B)
    val numberColor = Color(0xFFFBBF24)
    val tagColor = Color(0xFFF472B6)

    return buildAnnotatedString {
        append(code)

        // Comments (//, #, /* ... */)
        val commentRegex = Regex("(//.*|#.*|/\\*[\\s\\S]*?\\*/|<!--[\\s\\S]*?-->)")
        commentRegex.findAll(code).forEach {
            addStyle(SpanStyle(color = commentColor, fontStyle = FontStyle.Italic), it.range.first, it.range.last + 1)
        }

        // Strings
        val stringRegex = Regex("(\"([^\"\\\\]|\\\\.)*\"|'([^'\\\\]|\\\\.)*')")
        stringRegex.findAll(code).forEach {
            addStyle(SpanStyle(color = stringColor), it.range.first, it.range.last + 1)
        }

        // HTML/XML Tags if html/xml
        if (language.lowercase() in setOf("html", "xml", "php")) {
            val tagRegex = Regex("</?[a-zA-Z0-9\\-]+")
            tagRegex.findAll(code).forEach {
                addStyle(SpanStyle(color = tagColor, fontWeight = FontWeight.SemiBold), it.range.first, it.range.last + 1)
            }
        }

        // Numbers
        val numRegex = Regex("\\b\\d+(\\.\\d+)?\\b")
        numRegex.findAll(code).forEach {
            addStyle(SpanStyle(color = numberColor), it.range.first, it.range.last + 1)
        }

        // Keywords
        val wordRegex = Regex("\\b[a-zA-Z_][a-zA-Z0-9_]*\\b")
        wordRegex.findAll(code).forEach {
            if (it.value in keywords) {
                addStyle(SpanStyle(color = keywordColor, fontWeight = FontWeight.SemiBold), it.range.first, it.range.last + 1)
            }
        }
    }
}

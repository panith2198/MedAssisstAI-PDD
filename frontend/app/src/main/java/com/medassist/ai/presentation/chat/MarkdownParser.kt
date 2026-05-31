package com.medassist.ai.presentation.chat

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp

/**
 * Production-level Markdown → AnnotatedString parser.
 *
 * Supported syntax:
 *   **bold**          – bold weight
 *   *italic*          – italic style
 *   ***bold italic*** – both
 *   `code`            – monospace + code color
 *   ~~strike~~        – strikethrough
 *   __underline__     – underline
 *   [text](url)       – underlined link color (no click here — handled at call site)
 */
object MarkdownParser {

    // ── Public API ────────────────────────────────────────────────────────────

    fun parse(text: String, isDark: Boolean): AnnotatedString {
        val colors = resolveColors(isDark)
        return buildAnnotatedString {
            parseInline(text, colors)
        }
    }

    // ── Inline parsing ────────────────────────────────────────────────────────

    private fun AnnotatedString.Builder.parseInline(text: String, c: InlineColors) {
        var i = 0
        val len = text.length

        while (i < len) {
            when {
                // Bold-italic ***
                i + 2 < len && text[i] == '*' && text[i+1] == '*' && text[i+2] == '*' -> {
                    val end = text.indexOf("***", i + 3)
                    if (end != -1) {
                        pushStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, color = c.bold))
                        parseInline(text.substring(i + 3, end), c)
                        pop()
                        i = end + 3; continue
                    }
                }

                // Bold **
                i + 1 < len && text[i] == '*' && text[i+1] == '*' -> {
                    val end = text.indexOf("**", i + 2)
                    if (end != -1) {
                        pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = c.bold))
                        parseInline(text.substring(i + 2, end), c)
                        pop()
                        i = end + 2; continue
                    }
                }

                // Italic *
                text[i] == '*' -> {
                    val end = text.indexOf('*', i + 1)
                    if (end != -1 && (end + 1 >= len || text[end + 1] != '*')) {
                        pushStyle(SpanStyle(fontStyle = FontStyle.Italic, color = c.italic))
                        parseInline(text.substring(i + 1, end), c)
                        pop()
                        i = end + 1; continue
                    }
                }

                // Strikethrough ~~
                i + 1 < len && text[i] == '~' && text[i+1] == '~' -> {
                    val end = text.indexOf("~~", i + 2)
                    if (end != -1) {
                        pushStyle(SpanStyle(textDecoration = TextDecoration.LineThrough, color = c.muted))
                        parseInline(text.substring(i + 2, end), c)
                        pop()
                        i = end + 2; continue
                    }
                }

                // Underline __
                i + 1 < len && text[i] == '_' && text[i+1] == '_' -> {
                    val end = text.indexOf("__", i + 2)
                    if (end != -1) {
                        pushStyle(SpanStyle(textDecoration = TextDecoration.Underline))
                        parseInline(text.substring(i + 2, end), c)
                        pop()
                        i = end + 2; continue
                    }
                }

                // Inline code `
                text[i] == '`' -> {
                    val end = text.indexOf('`', i + 1)
                    if (end != -1) {
                        pushStyle(SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium,
                            color = c.code,
                            background = c.codeBg,
                            fontSize = 13.sp
                        ))
                        append(text.substring(i + 1, end))
                        pop()
                        i = end + 1; continue
                    }
                }

                // Markdown link [label](url)
                text[i] == '[' -> {
                    val labelEnd = text.indexOf(']', i + 1)
                    if (labelEnd != -1 && labelEnd + 1 < len && text[labelEnd + 1] == '(') {
                        val urlEnd = text.indexOf(')', labelEnd + 2)
                        if (urlEnd != -1) {
                            val label = text.substring(i + 1, labelEnd)
                            pushStyle(SpanStyle(
                                color = c.link,
                                textDecoration = TextDecoration.Underline
                            ))
                            append(label)
                            pop()
                            i = urlEnd + 1; continue
                        }
                    }
                }
            }

            append(text[i])
            i++
        }
    }

    // ── Color helpers ─────────────────────────────────────────────────────────

    private data class InlineColors(
        val bold: Color,
        val italic: Color,
        val code: Color,
        val codeBg: Color,
        val muted: Color,
        val link: Color,
    )

    private fun resolveColors(isDark: Boolean) = InlineColors(
        bold   = if (isDark) Color(0xFFE2EBF7) else Color(0xFF0D1B2E),
        italic = if (isDark) Color(0xFFB0C4DE) else Color(0xFF374151),
        code   = if (isDark) Color(0xFF90C4FF) else Color(0xFF1565C0),
        codeBg = if (isDark) Color(0x2290C4FF) else Color(0x141565C0),
        muted  = if (isDark) Color(0xFF6B7280) else Color(0xFF9CA3AF),
        link   = if (isDark) Color(0xFF60A5FA) else Color(0xFF1D4ED8),
    )
}
@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.medassist.ai.presentation.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

// ─────────────────────────────────────────────────────────────────────────────
// Entry point — call this with the raw AI JSON string from the API
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Top-level composable.
 * Accepts the raw JSON string from the AI. Handles:
 *  - Valid JSON objects / arrays
 *  - Cutoff / truncated JSON (best-effort partial render)
 *  - Plain text fallback
 *
 * The renderer unwraps common wrapper keys ("translation", "response",
 * "data", "result") so the actual payload is always shown at the top level.
 */
@Composable
fun StructuredResponseCard(
    rawJson: String,
    isDark: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = RendererColors(isDark)
    val parsed = rememberParsedJson(rawJson)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp))
            .background(colors.cardBg)
            .border(
                1.dp,
                colors.cardBorder,
                RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (parsed) {
            is ParseResult.Success -> {
                // Unwrap wrapper keys transparently
                val unwrapped = unwrapRoot(parsed.value)
                JsonNodeView(node = unwrapped, depth = 0, colors = colors, isDark = isDark, parentLabel = "")
            }

            is ParseResult.Partial -> {
                // Truncated JSON — show what we could parse + a warning banner
                val unwrapped = unwrapRoot(parsed.value)
                JsonNodeView(node = unwrapped, depth = 0, colors = colors, isDark = isDark, parentLabel = "")
                CutoffBanner(colors)
            }

            is ParseResult.PlainText -> {
                Text(
                    text = parsed.text,
                    color = colors.bodyText,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Core recursive node renderer
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun JsonNodeView(
    node: JsonNode,
    depth: Int,
    colors: RendererColors,
    isDark: Boolean,
    parentLabel: String = ""
) {
    when (node) {
        is JsonNode.Obj  -> ObjectNodeView(node, depth, colors, isDark)
        is JsonNode.Arr  -> ArrayNodeView(node, depth, colors, isDark, parentLabel)
        is JsonNode.Leaf -> LeafNodeView(node, depth, colors)
    }
}

// ── Object  ───────────────────────────────────────────────────────────────────

@Composable
private fun ObjectNodeView(
    node: JsonNode.Obj,
    depth: Int,
    colors: RendererColors,
    isDark: Boolean
) {
    val indentStart = (depth * 12).dp

    Column(
        modifier = if (depth > 0)
            Modifier
                .fillMaxWidth()
                .padding(start = indentStart)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, colors.nestBorder(depth), RoundedCornerShape(10.dp))
                .background(colors.nestBg(depth))
                .padding(10.dp)
        else
            Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        node.entries.forEach { (key, value) ->
            KeyedEntryView(key = key, value = value, depth = depth, colors = colors, isDark = isDark)
        }
    }
}

@Composable
private fun KeyedEntryView(
    key: String,
    value: JsonNode,
    depth: Int,
    colors: RendererColors,
    isDark: Boolean
) {
    val label = formatKey(key)

    when (value) {
        // Leaf → inline label + value on same row (or stacked for long text)
        is JsonNode.Leaf -> {
            val text = value.display
            if (text.length > 80) {
                // Long text → label above, full text below
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    SectionLabel(label, colors)
                    Text(
                        text = text,
                        color = colors.bodyText,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }
            } else {
                // Short → inline pill style
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "$label:",
                        color = colors.accentTeal,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.3.sp,
                        modifier = Modifier.widthIn(min = 80.dp)
                    )
                    Text(
                        text = text,
                        color = colors.bodyText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Array → label as section header, items below
        is JsonNode.Arr -> {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SectionLabel(label, colors)
                ArrayNodeView(node = value, depth = depth, colors = colors, isDark = isDark, parentLabel = label)
            }
        }

        // Nested object → label as subheading, card below
        is JsonNode.Obj -> {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SubHeading(label = label, depth = depth, colors = colors)
                ObjectNodeView(node = value, depth = depth + 1, colors = colors, isDark = isDark)
            }
        }
    }
}

// ── Array  ────────────────────────────────────────────────────────────────────

@Composable
private fun ArrayNodeView(
    node: JsonNode.Arr,
    depth: Int,
    colors: RendererColors,
    isDark: Boolean,
    parentLabel: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        node.items.forEachIndexed { index, item ->
            when (item) {
                // String item → bullet
                is JsonNode.Leaf -> {
                    BulletItem(text = item.display, index = index, colors = colors)
                }

                // Object item → numbered card
                is JsonNode.Obj -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Index badge with context
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(colors.accentTeal.copy(alpha = 0.08f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = getIndexLabel(parentLabel, index).uppercase(),
                                color = colors.accentTeal,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        }
                        ObjectNodeView(
                            node = item,
                            depth = depth + 1,
                            colors = colors,
                            isDark = isDark
                        )
                    }
                }

                // Nested array → recurse
                is JsonNode.Arr -> {
                    ArrayNodeView(node = item, depth = depth + 1, colors = colors, isDark = isDark, parentLabel = parentLabel)
                }
            }
        }
    }
}

// ── Leaf ──────────────────────────────────────────────────────────────────────

@Composable
private fun LeafNodeView(node: JsonNode.Leaf, depth: Int, colors: RendererColors) {
    Text(
        text = node.display,
        color = colors.bodyText,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        modifier = if (depth > 0) Modifier.padding(start = (depth * 8).dp) else Modifier
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// Small helper composables
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun SectionLabel(label: String, colors: RendererColors) {
    Text(
        text = label.uppercase(),
        color = colors.accentTeal,
        fontSize = 10.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 0.8.sp
    )
}

@Composable
private fun SubHeading(label: String, depth: Int, colors: RendererColors) {
    val size = maxOf(13 - depth, 10).sp
    val weight = if (depth == 0) FontWeight.Bold else FontWeight.SemiBold
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(14.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(colors.accentTeal.copy(alpha = 0.6f))
        )
        Text(
            text = label,
            color = colors.headingText,
            fontSize = size,
            fontWeight = weight,
            letterSpacing = 0.2.sp
        )
    }
}

@Composable
private fun BulletItem(text: String, index: Int, colors: RendererColors) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = "•",
            color = colors.accentTeal,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 1.dp)
        )
        Text(
            text = text,
            color = colors.bodyText,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun CutoffBanner(colors: RendererColors) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFFF59E0B).copy(alpha = 0.1f))
            .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.25f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("⚠", color = Color(0xFFF59E0B), fontSize = 11.sp)
        Text(
            text = "Response was cut off — partial content shown above.",
            color = Color(0xFFF59E0B),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// JSON parsing & data model
// ─────────────────────────────────────────────────────────────────────────────

/** Sealed tree model that mirrors JSON structure */
private sealed class JsonNode {
    data class Obj(val entries: List<Pair<String, JsonNode>>) : JsonNode()
    data class Arr(val items: List<JsonNode>)                 : JsonNode()
    data class Leaf(val display: String)                      : JsonNode()
}

private sealed class ParseResult {
    data class Success(val value: JsonNode) : ParseResult()
    data class Partial(val value: JsonNode) : ParseResult()
    data class PlainText(val text: String)  : ParseResult()
}

/**
 * Attempts to parse [raw]:
 *  1. Full valid JSON → Success
 *  2. Truncated JSON  → repair by closing unclosed brackets, then Partial
 *  3. Neither         → PlainText
 */
@Composable
private fun rememberParsedJson(raw: String): ParseResult {
    return remember(raw) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return@remember ParseResult.PlainText("")

        // Try full parse first
        tryParseNode(trimmed)?.let { return@remember ParseResult.Success(it) }

        // Try repairing truncated JSON
        val repaired = repairTruncatedJson(trimmed)
        if (repaired != null) {
            tryParseNode(repaired)?.let { return@remember ParseResult.Partial(it) }
        }

        // Fallback: plain text
        ParseResult.PlainText(trimmed)
    }
}

private fun tryParseNode(text: String): JsonNode? {
    return try {
        when {
            text.startsWith("{") -> jsonObjToNode(JSONObject(text))
            text.startsWith("[") -> jsonArrToNode(JSONArray(text))
            else -> null
        }
    } catch (_: JSONException) {
        null
    }
}

private fun jsonObjToNode(obj: JSONObject): JsonNode.Obj {
    val entries = mutableListOf<Pair<String, JsonNode>>()
    val keys = obj.keys()
    while (keys.hasNext()) {
        val k = keys.next()
        val v = obj.opt(k) ?: continue
        if (v == JSONObject.NULL) continue
        entries.add(k to anyToNode(v))
    }
    return JsonNode.Obj(entries)
}

private fun jsonArrToNode(arr: JSONArray): JsonNode.Arr {
    val items = mutableListOf<JsonNode>()
    for (i in 0 until arr.length()) {
        val v = arr.opt(i) ?: continue
        if (v == JSONObject.NULL) continue
        items.add(anyToNode(v))
    }
    return JsonNode.Arr(items)
}

private fun anyToNode(v: Any): JsonNode = when (v) {
    is JSONObject -> jsonObjToNode(v)
    is JSONArray  -> jsonArrToNode(v)
    else          -> JsonNode.Leaf(v.toString().trim().trimQuotes())
}

/** Repair truncated JSON by counting unclosed brackets and appending closers */
private fun repairTruncatedJson(raw: String): String? {
    val sb = StringBuilder(raw.trimEnd().trimEnd(',').trimEnd())

    // Track brace/bracket depth via a simple stack
    val stack = ArrayDeque<Char>()
    var inString = false
    var prevChar = ' '
    for (ch in raw) {
        when {
            ch == '"' && prevChar != '\\'  -> inString = !inString
            !inString && ch == '{' -> stack.addLast('{')
            !inString && ch == '[' -> stack.addLast('[')
            !inString && ch == '}' -> if (stack.lastOrNull() == '{') stack.removeLast()
            !inString && ch == ']' -> if (stack.lastOrNull() == '[') stack.removeLast()
        }
        prevChar = ch
    }

    if (stack.isEmpty()) return null  // was already well-formed, parse failure is real

    // If currently inside an open string, close it
    if (inString) sb.append('"')

    // Close all unclosed containers in reverse
    stack.reversed().forEach { opener ->
        sb.append(if (opener == '{') '}' else ']')
    }

    return sb.toString()
}

// ─────────────────────────────────────────────────────────────────────────────
// Root unwrapping — strips transparent wrapper keys
// ─────────────────────────────────────────────────────────────────────────────

private val WRAPPER_KEYS = setOf("translation", "response", "data", "result", "output")

/**
 * If the top-level object has exactly ONE key that is a known wrapper,
 * unwrap it transparently. Repeat until no more wrappers.
 */
private fun unwrapRoot(node: JsonNode): JsonNode {
    var current = node
    while (true) {
        val obj = current as? JsonNode.Obj ?: break
        if (obj.entries.size == 1 && obj.entries[0].first in WRAPPER_KEYS) {
            current = obj.entries[0].second
        } else {
            break
        }
    }
    return current
}

// ─────────────────────────────────────────────────────────────────────────────
// Color tokens
// ─────────────────────────────────────────────────────────────────────────────

private class RendererColors(val isDark: Boolean) {
    val cardBg      = if (isDark) Color(0xFF1E293B) else Color(0xFFFFFFFF)
    val cardBorder  = if (isDark) Color(0xFF2D3F55) else Color(0xFFE3F2FD)
    val headingText = if (isDark) Color(0xFFE2EBF7) else Color(0xFF0D1B2E)
    val bodyText    = if (isDark) Color(0xFFB8C9DC) else Color(0xFF374151)
    val mutedText   = if (isDark) Color(0xFF607D8B) else Color(0xFF9CA3AF)
    val accentTeal  = Color(0xFF00695C)

    /** Returns progressively lighter nest background per depth */
    fun nestBg(depth: Int): Color = when {
        isDark -> when (depth % 3) {
            0    -> Color(0xFF1E293B)
            1    -> Color(0xFF1A2535)
            else -> Color(0xFF162030)
        }
        else -> when (depth % 3) {
            0    -> Color(0xFFF8FBFF)
            1    -> Color(0xFFF0F7FF)
            else -> Color(0xFFEAF3FF)
        }
    }

    /** Returns progressively faded border per depth */
    fun nestBorder(depth: Int): Color {
        val alpha = maxOf(0.4f - depth * 0.1f, 0.1f)
        return (if (isDark) Color(0xFF2D3F55) else Color(0xFFDEEAFF)).copy(alpha = alpha)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Helpers
// ─────────────────────────────────────────────────────────────────────────────

private fun formatKey(key: String): String =
    key.replace("_", " ")
        .split(" ")
        .filter { it.isNotBlank() }
        .joinToString(" ") { w ->
            w.lowercase().replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }

private fun String.trimQuotes(): String =
    if (length >= 2 && startsWith('"') && endsWith('"')) substring(1, length - 1) else this

private fun getIndexLabel(parentLabel: String, index: Int): String {
    val singular = when {
        parentLabel.contains("diagnosis", ignoreCase = true) || parentLabel.contains("diagnoses", ignoreCase = true) -> "Diagnosis"
        parentLabel.contains("interpretation", ignoreCase = true) -> "Interpretation"
        parentLabel.contains("condition", ignoreCase = true) -> "Condition"
        parentLabel.contains("biomarker", ignoreCase = true) || parentLabel.contains("detail", ignoreCase = true) -> "Detail"
        parentLabel.contains("symptom", ignoreCase = true) -> "Symptom"
        parentLabel.contains("step", ignoreCase = true) -> "Step"
        parentLabel.contains("recommendation", ignoreCase = true) -> "Recommendation"
        else -> "Item"
    }
    return "$singular ${index + 1}"
}

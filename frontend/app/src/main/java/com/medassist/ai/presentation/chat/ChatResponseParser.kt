package com.medassist.ai.presentation.chat

import org.json.JSONArray
import org.json.JSONObject

// ─────────────────────────────────────────────────────────────────────────────
// Domain Models
// ─────────────────────────────────────────────────────────────────────────────

sealed class ParsedResponse {
    /** Raw text or markdown — no JSON detected */
    data class PlainText(val text: String) : ParsedResponse()

    /** Fully structured medical / AI response */
    data class Structured(val card: ResponseCard) : ParsedResponse()
}

/**
 * A ResponseCard is the top-level rendered unit for one AI message.
 * It is composed of ordered [Section]s, each of which renders differently.
 */
data class ResponseCard(
    val sections: List<Section>,
    val urgency: UrgencyInfo? = null,
    val disclaimer: String? = null
)

data class UrgencyInfo(
    val level: UrgencyLevel,
    val reason: String
)

enum class UrgencyLevel { LOW, MEDIUM, HIGH, EMERGENCY }

/** Every distinct block in a rendered AI message is a Section. */
sealed class Section {

    /** A single primary message paragraph */
    data class MessageBlock(val text: String) : Section()

    /** A titled list of string bullet points */
    data class BulletList(
        val title: String,
        val icon: SectionIcon = SectionIcon.BULLET,
        val items: List<String>
    ) : Section()

    /** A titled list of key→value pairs (e.g. requested values, parameters) */
    data class KeyValueList(
        val title: String,
        val icon: SectionIcon = SectionIcon.INFO,
        val entries: List<Pair<String, String>>
    ) : Section()

    /** Differential diagnoses / interpretations with category + description + optional examples */
    data class DiagnosisList(
        val title: String,
        val items: List<DiagnosisItem>
    ) : Section()

    /** A single labelled callout block (advice, next_steps, summary, disclaimer) */
    data class CalloutBlock(
        val title: String,
        val body: String,
        val style: CalloutStyle
    ) : Section()

    /** A horizontal rule separator */
    object Divider : Section()

    /** Inline code or monospaced block */
    data class CodeBlock(val language: String, val code: String) : Section()

    /** A table: header row + data rows */
    data class TableBlock(
        val title: String,
        val headers: List<String>,
        val rows: List<List<String>>
    ) : Section()
}

data class DiagnosisItem(
    val name: String,
    val description: String,
    val probability: Int? = null,   // 0-100 if present
    val examples: List<String> = emptyList(),
    val status: String? = null
)

enum class SectionIcon {
    BULLET, INFO, WARNING, CHECK, LIST, MEDICAL, LAB, NEXT
}

enum class CalloutStyle {
    INFO,       // blue tint — general information
    ADVICE,     // teal tint — recommendations
    WARNING,    // amber tint — caution
    DANGER,     // red tint  — emergency / critical
    NEXT_STEPS, // purple tint — what to do next
    SUMMARY     // grey tint — summary
}

// ─────────────────────────────────────────────────────────────────────────────
// Parser
// ─────────────────────────────────────────────────────────────────────────────

object ChatResponseParser {

    // ── Entry point ──────────────────────────────────────────────────────────

    fun parse(raw: String): ParsedResponse {
        val trimmed = raw.trim()

        // Attempt JSON parse with repair & fallback
        if (looksLikeJson(trimmed)) {
            val repaired = repairJson(trimmed)
            try {
                val json = JSONObject(repaired)
                val card = buildCard(json)
                if (card.sections.isNotEmpty()) {
                    return ParsedResponse.Structured(card)
                }
            } catch (e: Exception) {
                // Try regex extraction fallback
                val fallbackMsg = extractMessageFromMalformedJson(trimmed)
                if (!fallbackMsg.isNullOrBlank()) {
                    return ParsedResponse.Structured(
                        ResponseCard(
                            sections = listOf(Section.MessageBlock(fallbackMsg))
                        )
                    )
                }
            }
        }

        // Attempt JSON array at root
        if (trimmed.startsWith("[")) {
            try {
                val arr = JSONArray(trimmed)
                return ParsedResponse.Structured(buildCardFromArray(arr))
            } catch (_: Exception) { /* fall through */ }
        }

        // Markdown / plain text
        return ParsedResponse.PlainText(trimmed)
    }

    private fun looksLikeJson(s: String): Boolean {
        val trimmed = s.trim()
        return trimmed.startsWith("{") || trimmed.contains(Regex("""^[\s\S]*?\{\s*"(?:response|interpretation|data|result|message|content)"\s*:"""))
    }

    private fun repairJson(raw: String): String {
        var s = raw.trim()
        if (!s.startsWith("{") && !s.startsWith("[")) {
            val firstBrace = s.indexOf('{')
            val firstBracket = s.indexOf('[')
            if (firstBrace != -1 && (firstBracket == -1 || firstBrace < firstBracket)) {
                s = s.substring(firstBrace)
            } else if (firstBracket != -1) {
                s = s.substring(firstBracket)
            } else {
                return s
            }
        }
        
        val stack = mutableListOf<Char>()
        var inString = false
        var escaped = false
        
        for (i in s.indices) {
            val c = s[i]
            if (escaped) {
                escaped = false
                continue
            }
            if (c == '\\') {
                escaped = true
                continue
            }
            if (c == '"') {
                inString = !inString
                continue
            }
            if (!inString) {
                if (c == '{' || c == '[') {
                    stack.add(c)
                } else if (c == '}' || c == ']') {
                    if (stack.isNotEmpty()) {
                        val open = stack.last()
                        if ((c == '}' && open == '{') || (c == ']' && open == '[')) {
                            stack.removeAt(stack.size - 1)
                        }
                    }
                }
            }
        }
        
        val repaired = StringBuilder(s)
        if (inString) {
            repaired.append('"')
        }
        
        for (j in stack.indices.reversed()) {
            val open = stack[j]
            if (open == '{') {
                val temp = repaired.toString().trim()
                if (temp.endsWith(",")) {
                    repaired.setLength(repaired.length - 1)
                }
                repaired.append('}')
            } else if (open == '[') {
                val temp = repaired.toString().trim()
                if (temp.endsWith(",")) {
                    repaired.setLength(repaired.length - 1)
                }
                repaired.append(']')
            }
        }
        
        return repaired.toString()
    }

    private fun extractMessageFromMalformedJson(s: String): String? {
        val keys = listOf("response", "summary", "message", "reply", "content", "interpretation", "explanation")
        for (key in keys) {
            val pattern = Regex(""""$key"\s*:\s*"(.*?)"""", RegexOption.DOT_MATCHES_ALL)
            val match = pattern.find(s)
            if (match != null) {
                val value = match.groupValues[1]
                return value.replace("\\n", "\n").replace("\\\"", "\"").replace("\\\\", "\\")
            }
        }
        return null
    }

    // ── Card builder from a JSONObject ───────────────────────────────────────

    private fun buildCard(root: JSONObject): ResponseCard {
        // Unwrap common outer wrappers
        val data = root.optJSONObject("response")
            ?: root.optJSONObject("data")
            ?: root.optJSONObject("result")
            ?: root.optJSONObject("interpretation")
            ?: root

        val sections = mutableListOf<Section>()

        // Check if this is an error JSON response
        val isError = root.has("error") || 
                (root.has("detail") && resolveString(root, "status", "type").lowercase().contains("error")) ||
                (root.has("status") && resolveString(root, "status").lowercase().contains("error"))
                
        if (isError) {
            val errorMsg = resolveString(root, "error", "detail", "message", "response")
            val code = resolveString(root, "code", "type", "status").ifBlank { "Error" }.uppercase()
            sections += Section.CalloutBlock(
                title = code,
                body = errorMsg.ifBlank { "An error occurred while processing the request." },
                style = CalloutStyle.DANGER
            )
            return ResponseCard(sections = sections, urgency = null, disclaimer = null)
        }

        // ── 1. Primary message ────────────────────────────────────────────────
        var message = resolveString(data,
            "message", "reply", "content", "summary", "interpretation",
            "answer", "text", "response", "explanation", "greeting", "welcome", "intro"
        )
        if (message.isBlank()) {
            for (key in data.keys()) {
                val value = data.optString(key, "")
                if (value.isNotBlank() && value != "null" && !value.startsWith("{") && !value.startsWith("[")) {
                    message = value
                    break
                }
            }
        }
        if (message.isNotBlank()) {
            sections += Section.MessageBlock(message)
        }

        // ── 2. Urgency ────────────────────────────────────────────────────────
        val urgencyStr = resolveString(data, "urgency", "urgency_level", "severity")
        val urgencyReason = resolveString(data, "urgency_reason", "urgency_explanation")
        val urgency = parseUrgency(urgencyStr, urgencyReason)

        // ── 3. Requested values / parameters (array of strings) ───────────────
        val requestedArr = data.optJSONArray("requested_values")
            ?: data.optJSONArray("required_values")
            ?: data.optJSONArray("needed_values")
        if (requestedArr != null) {
            val items = extractStringList(requestedArr)
            if (items.isNotEmpty()) {
                sections += Section.BulletList(
                    title = "Values Needed",
                    icon = SectionIcon.LAB,
                    items = items
                )
            }
        }

        // ── 4. Symptoms identified ─────────────────────────────────────────────
        val symptomsArr = data.optJSONArray("symptoms_identified")
            ?: data.optJSONArray("symptoms")
        if (symptomsArr != null) {
            val items = extractMixedList(symptomsArr)
            if (items.isNotEmpty()) {
                sections += Section.BulletList(
                    title = "Symptoms Identified",
                    icon = SectionIcon.MEDICAL,
                    items = items
                )
            }
        }

        // ── 5. Differential diagnoses / interpretations ────────────────────────
        val diffArr = data.optJSONArray("differential_diagnoses")
            ?: data.optJSONArray("interpretations")
            ?: data.optJSONArray("diagnoses")
            ?: data.optJSONArray("conditions")
        if (diffArr != null) {
            val items = extractDiagnosisList(diffArr)
            if (items.isNotEmpty()) {
                val title = when {
                    data.has("differential_diagnoses") -> "Possible Diagnoses"
                    data.has("interpretations") -> "Interpretations"
                    else -> "Possible Conditions"
                }
                sections += Section.DiagnosisList(title = title, items = items)
            }
        }

        // ── Detailed Biomarker analysis / breakdowns ──────────────────────────
        val breakdownArr = data.optJSONArray("detailed_breakdown")
            ?: data.optJSONArray("breakdown")
            ?: data.optJSONArray("biomarkers_list")
        if (breakdownArr != null) {
            val items = mutableListOf<DiagnosisItem>()
            for (i in 0 until breakdownArr.length()) {
                val item = breakdownArr.optJSONObject(i) ?: continue
                val bio = resolveString(item, "biomarker", "name", "test")
                val valStr = resolveString(item, "value", "result")
                val ref = resolveString(item, "reference_range", "range", "reference")
                val statusStr = resolveString(item, "status", "flag").uppercase()
                val significance = resolveString(item, "clinical_significance", "significance", "description")
                val causes = extractStringList(item.optJSONArray("possible_causes") ?: JSONArray())
                
                val displayName = "$bio: $valStr"
                val desc = (if (significance.isNotBlank()) "$significance\n" else "") + 
                           (if (ref.isNotBlank()) "Reference Range: $ref" else "")
                
                if (bio.isNotBlank()) {
                    items += DiagnosisItem(
                        name = displayName,
                        description = desc,
                        probability = null,
                        examples = causes,
                        status = statusStr.takeIf { it.isNotBlank() }
                    )
                }
            }
            if (items.isNotEmpty()) {
                sections += Section.DiagnosisList(
                    title = "Detailed Biomarker Analysis",
                    items = items
                )
            }
        }

        // ── 6. Biomarkers / lab values as key→value list ───────────────────────
        val biomarkerObj = data.optJSONObject("biomarkers")
            ?: data.optJSONObject("lab_values")
            ?: data.optJSONObject("test_results")
        if (biomarkerObj != null) {
            val entries = extractObjectAsKV(biomarkerObj)
            if (entries.isNotEmpty()) {
                sections += Section.KeyValueList(
                    title = "Lab Values",
                    icon = SectionIcon.LAB,
                    entries = entries
                )
            }
        }

        // ── 7. Steps / instructions (array) ────────────────────────────────────
        val stepsArr = data.optJSONArray("steps")
            ?: data.optJSONArray("instructions")
            ?: data.optJSONArray("recommendations")
            ?: data.optJSONArray("when_to_seek_care_points")
        if (stepsArr != null) {
            val items = extractStringList(stepsArr)
            if (items.isNotEmpty()) {
                val title = when {
                    data.has("steps") -> "Steps"
                    data.has("instructions") -> "Instructions"
                    data.has("recommendations") -> "Recommendations"
                    else -> "When to Seek Care"
                }
                sections += Section.BulletList(
                    title = title,
                    icon = SectionIcon.NEXT,
                    items = items
                )
            }
        }

        // ── 8. Additional string-array fields (generic catch-all) ──────────────
        val knownArrayFields = setOf(
            "requested_values", "required_values", "needed_values",
            "symptoms_identified", "symptoms",
            "differential_diagnoses", "interpretations", "diagnoses", "conditions",
            "steps", "instructions", "recommendations", "when_to_seek_care_points",
            "detailed_breakdown", "breakdown", "biomarkers_list"
        )
        for (key in data.keys()) {
            if (key in knownArrayFields) continue
            val arr = data.optJSONArray(key) ?: continue
            val items = extractStringList(arr)
            if (items.isNotEmpty()) {
                sections += Section.BulletList(
                    title = formatKey(key),
                    icon = SectionIcon.LIST,
                    items = items
                )
            }
        }

        // ── 9. Nested object fields (generic key→value catch-all) ──────────────
        val knownObjectFields = setOf("response", "data", "result", "biomarkers", "lab_values", "test_results")
        for (key in data.keys()) {
            if (key in knownObjectFields) continue
            val obj = data.optJSONObject(key) ?: continue
            val entries = extractObjectAsKV(obj)
            if (entries.isNotEmpty()) {
                sections += Section.KeyValueList(
                    title = formatKey(key),
                    icon = SectionIcon.INFO,
                    entries = entries
                )
            }
        }

        // ── 10. Callout blocks ─────────────────────────────────────────────────
        val advice = resolveString(data, "advice", "recommendation", "treatment_advice")
        if (advice.isNotBlank()) {
            sections += Section.CalloutBlock(
                title = "Medical Advice",
                body = advice,
                style = CalloutStyle.ADVICE
            )
        }

        val nextSteps = resolveString(data, "next_steps", "follow_up", "action_required")
        if (nextSteps.isNotBlank()) {
            sections += Section.CalloutBlock(
                title = "Next Steps",
                body = nextSteps,
                style = CalloutStyle.NEXT_STEPS
            )
        }

        val whenToSeek = resolveString(data, "when_to_seek_care", "seek_care", "emergency_signs")
        if (whenToSeek.isNotBlank()) {
            sections += Section.CalloutBlock(
                title = "When to Seek Care",
                body = whenToSeek,
                style = CalloutStyle.WARNING
            )
        }

        val summary = resolveString(data, "findings_summary", "overall_summary")
        if (summary.isNotBlank()) {
            sections += Section.CalloutBlock(
                title = "Summary",
                body = summary,
                style = CalloutStyle.SUMMARY
            )
        }

        val disclaimer = resolveString(data, "disclaimer", "medical_disclaimer")

        return ResponseCard(
            sections = sections,
            urgency = urgency,
            disclaimer = disclaimer.takeIf { it.isNotBlank() }
        )
    }

    private fun buildCardFromArray(arr: JSONArray): ResponseCard {
        val items = extractStringList(arr)
        return ResponseCard(
            sections = listOf(
                Section.BulletList(title = "Response", icon = SectionIcon.LIST, items = items)
            )
        )
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun resolveString(obj: JSONObject, vararg keys: String): String {
        for (key in keys) {
            val v = obj.optString(key, "").trim()
            if (v.isNotEmpty() && v != "null") return v
        }
        return ""
    }

    private fun extractStringList(arr: JSONArray): List<String> {
        val result = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            when (val v = arr.opt(i)) {
                is String -> if (v.isNotBlank()) result += v
                is JSONObject -> {
                    // Try to grab a label/name/value from the object
                    val s = resolveString(v, "name", "label", "value", "text", "item")
                    if (s.isNotBlank()) result += s
                }
                else -> {
                    val s = v?.toString() ?: continue
                    if (s.isNotBlank() && s != "null") result += s
                }
            }
        }
        return result
    }

    private fun extractMixedList(arr: JSONArray): List<String> {
        val result = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            when (val v = arr.opt(i)) {
                is String -> if (v.isNotBlank()) result += v
                is JSONObject -> {
                    val name = resolveString(v, "name", "symptom", "label")
                    val severity = resolveString(v, "severity", "intensity", "duration")
                    if (name.isNotBlank()) {
                        result += if (severity.isNotBlank()) "$name — $severity" else name
                    }
                }
                else -> v?.toString()?.takeIf { it.isNotBlank() }?.let { result += it }
            }
        }
        return result
    }

    private fun extractDiagnosisList(arr: JSONArray): List<DiagnosisItem> {
        val result = mutableListOf<DiagnosisItem>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val name = resolveString(item,
                "diagnosis", "condition", "category", "name", "title", "disease"
            )
            val description = resolveString(item,
                "description", "clinical_rationale", "explanation",
                "details", "notes", "rationale"
            )
            val probStr = item.optString("probability", "").replace("%", "").trim()
            val probability = probStr.toIntOrNull()
            val examples = extractMixedList(
                item.optJSONArray("examples")
                    ?: item.optJSONArray("symptoms")
                    ?: item.optJSONArray("symptoms_identified")
                    ?: JSONArray()
            )
            if (name.isNotBlank() || description.isNotBlank()) {
                result += DiagnosisItem(
                    name = name,
                    description = description,
                    probability = probability,
                    examples = examples
                )
            }
        }
        return result
    }

    private fun extractObjectAsKV(obj: JSONObject): List<Pair<String, String>> {
        val result = mutableListOf<Pair<String, String>>()
        for (key in obj.keys()) {
            val raw = obj.opt(key) ?: continue
            val value = when (raw) {
                is JSONArray  -> extractStringList(raw).joinToString(", ")
                is JSONObject -> {
                    val sb = StringBuilder()
                    for (k in raw.keys()) {
                        val v = raw.opt(k) ?: continue
                        val vStr = if (v is JSONArray) extractStringList(v).joinToString(", ") else v.toString()
                        if (vStr.isNotBlank() && vStr != "null") {
                            sb.append("• ${formatKey(k)}: $vStr\n")
                        }
                    }
                    sb.toString().trim()
                }
                else          -> {
                    val rawStr = raw.toString().trim()
                    if (rawStr.startsWith("{") && rawStr.endsWith("}")) {
                        try {
                            val nestedJson = JSONObject(rawStr)
                            val sb = StringBuilder()
                            for (k in nestedJson.keys()) {
                                val v = nestedJson.opt(k) ?: continue
                                val vStr = if (v is JSONArray) extractStringList(v).joinToString(", ") else v.toString()
                                if (vStr.isNotBlank() && vStr != "null") {
                                    sb.append("• ${formatKey(k)}: $vStr\n")
                                }
                            }
                            sb.toString().trim()
                        } catch (e: Exception) {
                            rawStr
                        }
                    } else {
                        rawStr
                    }
                }
            }
            if (value.isNotBlank() && value != "null") {
                result += Pair(formatKey(key), value)
            }
        }
        return result
    }

    private fun parseUrgency(level: String, reason: String): UrgencyInfo? {
        if (level.isBlank()) return null
        val ul = when (level.lowercase().trim()) {
            "low", "routine", "normal"                     -> UrgencyLevel.LOW
            "medium", "moderate", "watch"                  -> UrgencyLevel.MEDIUM
            "high", "urgent", "concerning"                 -> UrgencyLevel.HIGH
            "emergency", "critical", "immediate", "severe" -> UrgencyLevel.EMERGENCY
            else                                           -> UrgencyLevel.LOW
        }
        return UrgencyInfo(level = ul, reason = reason)
    }

    /** "next_steps" → "Next Steps", "when_to_seek_care" → "When to Seek Care" */
    private fun formatKey(key: String): String =
        key.replace('_', ' ')
            .split(' ')
            .joinToString(" ") { word ->
                word.replaceFirstChar { it.uppercase() }
            }
}
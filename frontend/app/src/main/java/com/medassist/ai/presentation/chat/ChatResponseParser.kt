package com.medassist.ai.presentation.chat

// ─────────────────────────────────────────────────────────────────────────────
// Domain Models
// ─────────────────────────────────────────────────────────────────────────────

sealed class ParsedResponse {
    /** Raw text or markdown — no JSON detected */
    data class PlainText(val text: String) : ParsedResponse()

    /** Fully structured medical / AI JSON response */
    data class Structured(val rawJson: String) : ParsedResponse()
}

// ─────────────────────────────────────────────────────────────────────────────
// Parser
// ─────────────────────────────────────────────────────────────────────────────

object ChatResponseParser {

    fun parse(raw: String): ParsedResponse {
        val trimmed = raw.trim()

        if (looksLikeJson(trimmed)) {
            return ParsedResponse.Structured(trimmed)
        }

        return ParsedResponse.PlainText(trimmed)
    }

    private fun looksLikeJson(s: String): Boolean {
        val trimmed = s.trim()
        return trimmed.startsWith("{") || trimmed.startsWith("[") || 
               trimmed.contains(Regex("""^[\s\S]*?\{\s*"(?:response|interpretation|translation|data|result|message|content)"\s*:"""))
    }
}
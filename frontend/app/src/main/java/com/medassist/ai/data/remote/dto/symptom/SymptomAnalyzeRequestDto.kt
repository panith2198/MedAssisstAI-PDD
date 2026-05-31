package com.medassist.ai.data.remote.dto.symptom

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

@Serializable
data class SymptomAnalyzeRequestDto(
    val text: String,
    val language: String = "en",
    @SerialName("include_history") val includeHistory: Boolean = true,
    @SerialName("urgency_check") val urgencyCheck: Boolean = true
)

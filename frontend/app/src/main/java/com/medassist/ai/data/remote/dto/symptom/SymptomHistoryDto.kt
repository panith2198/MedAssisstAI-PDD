package com.medassist.ai.data.remote.dto.symptom

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

@Serializable
data class SymptomHistoryDto(
    val items: List<SymptomAnalyzeResponseDto>,
    val total: Int,
    val page: Int,
    @SerialName("page_size") val pageSize: Int
)

package com.medassist.ai.data.remote.dto.symptom

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

@Serializable
data class SymptomAnalyzeResponseDto(
    @SerialName("check_id") val checkId: String,
    val text: String = "",
    @SerialName("created_at") val createdAt: String? = null,
    val urgency: String,
    @SerialName("urgency_reason") val urgencyReason: String?,
    @SerialName("symptoms_identified") val symptomsIdentified: List<SymptomIdentifiedDto>,
    @SerialName("differential_diagnoses") val differentialDiagnoses: List<SymptomDifferentialDto>,
    val advice: String,
    @SerialName("when_to_seek_care") val whenToSeekCare: String,
    val disclaimer: String,
    @SerialName("response_language") val responseLanguage: String
)

@Serializable
data class SymptomIdentifiedDto(
    val name: String,
    val icd10: String
)

@Serializable
data class SymptomDifferentialDto(
    val condition: String,
    val probability: String,
    val icd10: String
)

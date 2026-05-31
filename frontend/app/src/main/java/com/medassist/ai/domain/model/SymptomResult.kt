package com.medassist.ai.domain.model

data class SymptomResult(
    val checkId: String,
    val urgency: UrgencyLevel,
    val urgencyReason: String?,
    val symptomsIdentified: List<String>,
    val differentialDiagnoses: List<DifferentialDiagnosis>,
    val advice: String,
    val whenToSeekCare: String,
    val disclaimer: String
)

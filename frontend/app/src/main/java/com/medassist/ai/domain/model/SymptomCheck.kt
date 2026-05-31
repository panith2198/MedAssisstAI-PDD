package com.medassist.ai.domain.model

data class SymptomCheck(
    val checkId: String,
    val text: String,
    val urgency: UrgencyLevel,
    val urgencyReason: String?,
    val symptomsIdentified: List<String>,
    val differentialDiagnoses: List<DifferentialDiagnosis>,
    val advice: String,
    val whenToSeekCare: String,
    val disclaimer: String,
    val responseLanguage: String,
    val timestamp: Long
)

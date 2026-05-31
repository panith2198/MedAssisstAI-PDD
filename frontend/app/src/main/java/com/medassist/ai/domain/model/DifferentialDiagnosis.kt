package com.medassist.ai.domain.model

data class DifferentialDiagnosis(
    val condition: String,
    val probability: String,
    val icd10: String
)

package com.medassist.ai.domain.model

data class HealthProfile(
    val id: Int,
    val userId: Int,
    val heightCm: Double?,
    val weightKg: Double?,
    val bloodGroup: String?,
    val allergies: List<String>,
    val chronicConditions: List<String>,
    val currentMedications: List<String>,
    val familyHistory: Map<String, Any>?
)

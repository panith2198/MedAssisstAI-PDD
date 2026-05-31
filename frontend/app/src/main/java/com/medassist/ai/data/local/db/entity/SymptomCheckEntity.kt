package com.medassist.ai.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.medassist.ai.domain.model.DifferentialDiagnosis
import com.medassist.ai.domain.model.SymptomCheck

@Entity(tableName = "symptom_checks")
data class SymptomCheckEntity(
    @PrimaryKey val checkId: String,
    val text: String,
    val urgency: String,
    val urgencyReason: String?,
    val symptomsIdentified: List<String>,
    val differentialDiagnoses: List<DifferentialDiagnosis>,
    val advice: String,
    val whenToSeekCare: String,
    val disclaimer: String,
    val responseLanguage: String,
    val timestamp: Long
)

fun SymptomCheckEntity.toDomain(): SymptomCheck {
    return SymptomCheck(
        checkId = checkId,
        text = text,
        urgency = com.medassist.ai.domain.model.UrgencyLevel.fromString(urgency),
        urgencyReason = urgencyReason,
        symptomsIdentified = symptomsIdentified,
        differentialDiagnoses = differentialDiagnoses,
        advice = advice,
        whenToSeekCare = whenToSeekCare,
        disclaimer = disclaimer,
        responseLanguage = responseLanguage,
        timestamp = timestamp
    )
}

fun SymptomCheck.toEntity(): SymptomCheckEntity {
    return SymptomCheckEntity(
        checkId = checkId,
        text = text,
        urgency = urgency.name,
        urgencyReason = urgencyReason,
        symptomsIdentified = symptomsIdentified,
        differentialDiagnoses = differentialDiagnoses,
        advice = advice,
        whenToSeekCare = whenToSeekCare,
        disclaimer = disclaimer,
        responseLanguage = responseLanguage,
        timestamp = timestamp
    )
}

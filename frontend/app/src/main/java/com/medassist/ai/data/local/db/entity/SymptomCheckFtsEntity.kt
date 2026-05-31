package com.medassist.ai.data.local.db.entity

import androidx.room.Entity
import androidx.room.Fts4

@Fts4(contentEntity = SymptomCheckEntity::class)
@Entity(tableName = "symptom_checks_fts")
data class SymptomCheckFtsEntity(
    val text: String
)

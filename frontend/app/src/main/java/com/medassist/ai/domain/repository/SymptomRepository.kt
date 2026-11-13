package com.medassist.ai.domain.repository

import com.medassist.ai.domain.model.SymptomCheck
import com.medassist.ai.domain.model.SymptomResult
import com.medassist.ai.domain.usecase.symptom.Resource
import kotlinx.coroutines.flow.Flow

interface SymptomRepository {
    suspend fun analyzeSymptoms(
        text: String,
        language: String
    ): Flow<Resource<SymptomResult>>

    fun getLocalHistory(): Flow<List<SymptomCheck>>

    suspend fun refreshHistory(pageSize: Int): Result<List<SymptomCheck>>

    suspend fun deleteCheck(uuid: String): Resource<Unit>
}

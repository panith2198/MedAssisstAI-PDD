package com.medassist.ai.domain.usecase.symptom

import com.medassist.ai.domain.model.SymptomCheck
import com.medassist.ai.domain.repository.SymptomRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetSymptomHistoryUseCase @Inject constructor(
    private val symptomRepository: SymptomRepository
) {
    operator fun invoke(): Flow<List<SymptomCheck>> {
        return symptomRepository.getLocalHistory()
    }
}

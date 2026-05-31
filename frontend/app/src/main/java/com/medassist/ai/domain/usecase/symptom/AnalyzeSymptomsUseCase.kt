package com.medassist.ai.domain.usecase.symptom

import com.medassist.ai.domain.model.SymptomResult
import com.medassist.ai.domain.repository.SymptomRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import javax.inject.Inject

sealed interface Resource<out T> {
    object Loading : Resource<Nothing>
    data class Success<out T>(val data: T) : Resource<T>
    data class Error(val message: String) : Resource<Nothing>
}

class AnalyzeSymptomsUseCase @Inject constructor(
    private val symptomRepository: SymptomRepository
) {
    operator fun invoke(
        text: String,
        language: String
    ): Flow<Resource<SymptomResult>> = flow {
        if (text.isBlank()) {
            emit(Resource.Error("Please describe your symptoms"))
            return@flow
        }
        if (text.length < 10) {
            emit(Resource.Error("Please provide more detail"))
            return@flow
        }

        val supportedLanguages = listOf("en", "de", "es", "fr", "hi", "te", "ar")
        val validatedLang = if (language.lowercase().trim() in supportedLanguages) {
            language.lowercase().trim()
        } else {
            "en"
        }

        emitAll(symptomRepository.analyzeSymptoms(text, validatedLang))
    }
}

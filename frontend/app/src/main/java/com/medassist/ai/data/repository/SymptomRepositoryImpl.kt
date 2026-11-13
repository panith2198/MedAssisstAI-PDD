package com.medassist.ai.data.repository

import com.medassist.ai.data.local.db.dao.SymptomCheckDao
import com.medassist.ai.data.local.db.entity.SymptomCheckEntity
import com.medassist.ai.data.remote.api.SymptomApiService
import com.medassist.ai.data.remote.dto.symptom.SymptomAnalyzeRequestDto
import com.medassist.ai.data.remote.dto.symptom.SymptomAnalyzeResponseDto
import com.medassist.ai.data.remote.dto.symptom.SymptomDifferentialDto
import com.medassist.ai.domain.model.DifferentialDiagnosis
import com.medassist.ai.domain.model.SymptomCheck
import com.medassist.ai.domain.model.SymptomResult
import com.medassist.ai.domain.model.UrgencyLevel
import com.medassist.ai.domain.repository.SymptomRepository
import com.medassist.ai.domain.usecase.symptom.Resource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SymptomRepositoryImpl @Inject constructor(
    private val apiService: SymptomApiService,
    private val localDao: SymptomCheckDao
) : SymptomRepository {

    override suspend fun analyzeSymptoms(
        text: String,
        language: String
    ): Flow<Resource<SymptomResult>> = flow {
        emit(Resource.Loading)
        try {
            val response = apiService.analyzeSymptoms(
                SymptomAnalyzeRequestDto(
                    text = text,
                    language = language,
                    includeHistory = true
                )
            )
            if (!response.isSuccessful) {
                emit(Resource.Error("Symptom analysis failed with status code ${response.code()}"))
                return@flow
            }
            val body = response.body()
            if (body == null) {
                emit(Resource.Error("Empty response body from symptom analyze API"))
                return@flow
            }
            if (!body.success) {
                emit(Resource.Error(body.message))
                return@flow
            }
            val data = body.data
            if (data == null) {
                emit(Resource.Error("No symptom analysis data returned"))
                return@flow
            }

            // Cache to database
            val entity = data.toEntity(text, System.currentTimeMillis())
            localDao.insertCheck(entity)

            emit(Resource.Success(data.toDomain()))
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: "Analysis failed"))
        }
    }

    override fun getLocalHistory(): Flow<List<SymptomCheck>> {
        return localDao.getAllChecksFlow().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun refreshHistory(pageSize: Int): Result<List<SymptomCheck>> {
        return try {
            if (pageSize < 1) {
                return Result.failure(IllegalArgumentException("pageSize must be greater than zero"))
            }
            val entities = mutableListOf<SymptomCheckEntity>()
            var page = 1
            var total = Int.MAX_VALUE
            while (entities.size < total) {
                val response = apiService.getSymptomHistory(page, pageSize)
                if (!response.isSuccessful) {
                    return Result.failure(Exception("Failed to get symptom history with status code ${response.code()}"))
                }
                val body = response.body()
                    ?: return Result.failure(Exception("Empty response body from symptom history API"))
                if (!body.success) {
                    return Result.failure(Exception(body.message))
                }
                val data = body.data ?: return Result.failure(Exception("No symptom history returned"))
                total = data.total
                val pageEntities = data.items.map { dto ->
                    dto.toEntity(dto.text, System.currentTimeMillis())
                }
                entities.addAll(pageEntities)
                if (pageEntities.isEmpty()) break
                page++
            }
            localDao.replaceAll(entities)
            Result.success(entities.map { it.toDomain() })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteCheck(uuid: String): Resource<Unit> {
        return try {
            val response = apiService.deleteSymptomCheck(uuid)
            if (!response.isSuccessful) {
                return Resource.Error("Failed to delete symptom check with status code ${response.code()}")
            }
            val body = response.body()
                ?: return Resource.Error("Empty response body from delete symptom check API")
            if (!body.success) {
                return Resource.Error(body.message)
            }
            localDao.deleteCheckById(uuid)
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to delete symptom check")
        }
    }

    private fun SymptomAnalyzeResponseDto.toDomain(): SymptomResult {
        return SymptomResult(
            checkId = checkId,
            urgency = UrgencyLevel.fromString(urgency),
            urgencyReason = urgencyReason,
            symptomsIdentified = symptomsIdentified.map { it.name },
            differentialDiagnoses = differentialDiagnoses.map { it.toDomain() },
            advice = advice,
            whenToSeekCare = whenToSeekCare,
            disclaimer = disclaimer
        )
    }

    private fun SymptomAnalyzeResponseDto.toSymptomCheck(timestamp: Long): SymptomCheck {
        return SymptomCheck(
            checkId = checkId,
            text = text,
            urgency = UrgencyLevel.fromString(urgency),
            urgencyReason = urgencyReason,
            symptomsIdentified = symptomsIdentified.map { it.name },
            differentialDiagnoses = differentialDiagnoses.map { it.toDomain() },
            advice = advice,
            whenToSeekCare = whenToSeekCare,
            disclaimer = disclaimer,
            responseLanguage = responseLanguage,
            timestamp = timestamp
        )
    }

    private fun SymptomAnalyzeResponseDto.toEntity(originalText: String, defaultTimestamp: Long): SymptomCheckEntity {
        return SymptomCheckEntity(
            checkId = checkId,
            text = originalText,
            urgency = urgency,
            urgencyReason = urgencyReason,
            symptomsIdentified = symptomsIdentified.map { it.name },
            differentialDiagnoses = differentialDiagnoses.map { it.toDomain() },
            advice = advice,
            whenToSeekCare = whenToSeekCare,
            disclaimer = disclaimer,
            responseLanguage = responseLanguage,
            timestamp = parseTimestamp(createdAt, defaultTimestamp)
        )
    }

    private fun parseTimestamp(value: String?, fallback: Long): Long {
        if (value == null) return fallback
        return try {
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                isLenient = false
                timeZone = TimeZone.getTimeZone("UTC")
            }.parse(value.take(19))?.time ?: fallback
        } catch (_: ParseException) {
            fallback
        }
    }

    private fun SymptomCheckEntity.toDomain(): SymptomCheck {
        return SymptomCheck(
            checkId = checkId,
            text = text,
            urgency = UrgencyLevel.fromString(urgency),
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

    private fun SymptomDifferentialDto.toDomain(): DifferentialDiagnosis {
        return DifferentialDiagnosis(
            condition = condition,
            probability = probability,
            icd10 = icd10
        )
    }
}

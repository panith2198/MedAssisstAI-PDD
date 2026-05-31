package com.medassist.ai.data.repository

import com.medassist.ai.data.remote.dto.user.toMap
import com.medassist.ai.data.remote.api.HealthProfileUpdateRequest
import com.medassist.ai.data.remote.api.UserApiService
import com.medassist.ai.data.remote.api.UserProfileUpdateRequest
import com.medassist.ai.data.remote.dto.user.HealthProfileDto
import com.medassist.ai.data.remote.dto.user.UserDto
import com.medassist.ai.domain.model.HealthProfile
import com.medassist.ai.domain.model.User
import com.medassist.ai.domain.repository.UserRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepositoryImpl @Inject constructor(
    private val userApiService: UserApiService
) : UserRepository {

    override suspend fun getProfile(): Result<User> {
        return try {
            val response = userApiService.getProfile()
            if (!response.isSuccessful) {
                return Result.failure(Exception("Get profile failed with code ${response.code()}"))
            }
            val body = response.body() ?: return Result.failure(Exception("Empty profile response body"))
            if (!body.success) {
                return Result.failure(Exception(body.message))
            }
            val userDto = body.data ?: return Result.failure(Exception("No user data returned"))
            Result.success(userDto.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateProfile(
        fullName: String?,
        phone: String?,
        dateOfBirth: String?,
        gender: String?,
        preferredLang: String?
    ): Result<Unit> {
        return try {
            val response = userApiService.updateProfile(
                UserProfileUpdateRequest(
                    full_name = fullName,
                    phone = phone,
                    date_of_birth = dateOfBirth,
                    gender = gender,
                    preferred_lang = preferredLang
                )
            )
            if (!response.isSuccessful) {
                return Result.failure(Exception("Update profile failed with code ${response.code()}"))
            }
            val body = response.body() ?: return Result.failure(Exception("Empty update response body"))
            if (!body.success) {
                return Result.failure(Exception(body.message))
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateHealthProfile(
        heightCm: Double?,
        weightKg: Double?,
        bloodGroup: String?,
        allergies: List<String>,
        chronicConditions: List<String>,
        currentMedications: List<String>
    ): Result<Unit> {
        return try {
            val response = userApiService.updateHealthProfile(
                HealthProfileUpdateRequest(
                    height_cm = heightCm,
                    weight_kg = weightKg,
                    blood_group = bloodGroup,
                    allergies = allergies,
                    chronic_conditions = chronicConditions,
                    current_medications = currentMedications
                )
            )
            if (!response.isSuccessful) {
                return Result.failure(Exception("Update health profile failed with code ${response.code()}"))
            }
            val body = response.body() ?: return Result.failure(Exception("Empty health update response body"))
            if (!body.success) {
                return Result.failure(Exception(body.message))
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun UserDto.toDomain(): User {
        return User(
            id = id,
            uuid = uuid,
            email = email,
            fullName = fullName,
            phone = phone,
            dateOfBirth = dateOfBirth,
            gender = gender,
            preferredLang = preferredLang,
            isActive = isActive,
            isVerified = isVerified,
            role = role,
            healthProfile = healthProfile?.toDomain()
        )
    }

    private fun HealthProfileDto.toDomain(): HealthProfile {
        val familyHistoryMap: Map<String, Any>? = familyHistory?.toMap()
        return HealthProfile(
            id = id,
            userId = userId,
            heightCm = heightCm,
            weightKg = weightKg,
            bloodGroup = bloodGroup,
            allergies = allergies ?: emptyList(),
            chronicConditions = chronicConditions ?: emptyList(),
            currentMedications = currentMedications ?: emptyList(),
            familyHistory = familyHistoryMap
        )
    }
}

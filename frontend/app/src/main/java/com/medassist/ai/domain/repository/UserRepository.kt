package com.medassist.ai.domain.repository

import com.medassist.ai.domain.model.User

interface UserRepository {
    suspend fun getProfile(): Result<User>
    
    suspend fun updateProfile(
        fullName: String?,
        phone: String?,
        dateOfBirth: String?,
        gender: String?,
        preferredLang: String?
    ): Result<Unit>

    suspend fun updateHealthProfile(
        heightCm: Double?,
        weightKg: Double?,
        bloodGroup: String?,
        allergies: List<String>,
        chronicConditions: List<String>,
        currentMedications: List<String>
    ): Result<Unit>
}

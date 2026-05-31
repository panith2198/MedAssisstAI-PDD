package com.medassist.ai.domain.repository

import com.medassist.ai.domain.model.User

interface AuthRepository {
    suspend fun register(
        email: String,
        password: String,
        fullName: String,
        preferredLang: String,
        phone: String?,
        dateOfBirth: String?,
        gender: String
    ): Result<User>

    suspend fun login(email: String, password: String): Result<Unit>
    
    suspend fun logout(): Result<Unit>
    
    suspend fun verifyEmail(otpToken: String): Result<Unit>
    
    suspend fun forgotPassword(email: String): Result<Unit>
    
    suspend fun refreshToken(token: String): Result<String>
}

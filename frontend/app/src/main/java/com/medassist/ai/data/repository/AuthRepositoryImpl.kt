package com.medassist.ai.data.repository

import com.medassist.ai.data.local.preferences.TokenManager
import com.medassist.ai.data.remote.dto.user.toMap
import com.medassist.ai.data.remote.api.AuthApiService
import com.medassist.ai.data.remote.api.UserApiService
import com.medassist.ai.data.remote.dto.auth.ForgotPasswordRequestDto
import com.medassist.ai.data.remote.dto.auth.LoginRequestDto
import com.medassist.ai.data.remote.dto.auth.RegisterRequestDto
import com.medassist.ai.data.remote.dto.auth.TokenRefreshRequestDto
import com.medassist.ai.data.remote.dto.auth.VerifyEmailRequestDto
import com.medassist.ai.data.remote.dto.user.HealthProfileDto
import com.medassist.ai.data.remote.dto.user.UserDto
import com.medassist.ai.domain.model.HealthProfile
import com.medassist.ai.domain.model.User
import com.medassist.ai.domain.repository.AuthRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val authApiService: AuthApiService,
    private val userApiService: UserApiService,
    private val tokenManager: TokenManager
) : AuthRepository {

    override suspend fun register(
        email: String,
        password: String,
        fullName: String,
        preferredLang: String,
        phone: String?,
        dateOfBirth: String?,
        gender: String
    ): Result<User> {
        return try {
            val response = authApiService.register(
                RegisterRequestDto(
                    email = email,
                    password = password,
                    fullName = fullName,
                    phone = phone,
                    dateOfBirth = dateOfBirth,
                    gender = gender,
                    preferredLang = preferredLang
                )
            )
            if (!response.isSuccessful) {
                return Result.failure(Exception("Registration failed with status code ${response.code()}"))
            }
            val body = response.body() ?: return Result.failure(Exception("Empty response body from register API"))
            if (!body.success) {
                return Result.failure(Exception(body.message))
            }
            val loginResponse = body.data ?: return Result.failure(Exception("No data payload returned from registration"))
            
            tokenManager.saveTokensUnverified(loginResponse.accessToken, loginResponse.refreshToken)
            
            // Now fetch the profile to get full user data
            val profileResponse = userApiService.getProfile()
            if (!profileResponse.isSuccessful) {
                return Result.failure(Exception("Failed to fetch profile during registration with code ${profileResponse.code()}"))
            }
            val profileBody = profileResponse.body() ?: return Result.failure(Exception("Empty profile response during registration"))
            if (!profileBody.success) {
                return Result.failure(Exception(profileBody.message))
            }
            val userDto = profileBody.data ?: return Result.failure(Exception("No user data returned during registration"))
            Result.success(userDto.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun login(email: String, password: String): Result<Unit> {
        return try {
            val response = authApiService.login(LoginRequestDto(email, password))
            if (!response.isSuccessful) {
                return Result.failure(Exception("Login failed with status code ${response.code()}"))
            }
            val body = response.body() ?: return Result.failure(Exception("Empty response body from login API"))
            if (!body.success) {
                return Result.failure(Exception(body.message))
            }
            val loginResponse = body.data ?: return Result.failure(Exception("No login data payload returned"))
            
            tokenManager.saveAccessToken(loginResponse.accessToken)
            tokenManager.saveRefreshToken(loginResponse.refreshToken)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun logout(): Result<Unit> {
        return try {
            authApiService.logout()
            tokenManager.clearTokens()
            Result.success(Unit)
        } catch (e: Exception) {
            tokenManager.clearTokens() // Even if network fails, clear local credentials
            Result.success(Unit)
        }
    }

    override suspend fun verifyEmail(otpToken: String): Result<Unit> {
        return try {
            val response = authApiService.verifyEmail(VerifyEmailRequestDto(otpToken))
            if (!response.isSuccessful) {
                return Result.failure(Exception("Email verification failed with status code ${response.code()}"))
            }
            val body = response.body() ?: return Result.failure(Exception("Empty response body from verify email API"))
            if (!body.success) {
                return Result.failure(Exception(body.message))
            }
            tokenManager.setLoggedIn(true)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun forgotPassword(email: String): Result<Unit> {
        return try {
            val response = authApiService.forgotPassword(ForgotPasswordRequestDto(email))
            if (!response.isSuccessful) {
                return Result.failure(Exception("Forgot password request failed with status code ${response.code()}"))
            }
            val body = response.body() ?: return Result.failure(Exception("Empty response body from forgot password API"))
            if (!body.success) {
                return Result.failure(Exception(body.message))
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun refreshToken(token: String): Result<String> {
        return try {
            val response = authApiService.refresh(TokenRefreshRequestDto(token))
            if (!response.isSuccessful) {
                return Result.failure(Exception("Token refresh failed with status code ${response.code()}"))
            }
            val body = response.body() ?: return Result.failure(Exception("Empty response body from token refresh API"))
            if (!body.success) {
                return Result.failure(Exception(body.message))
            }
            val refreshResponse = body.data ?: return Result.failure(Exception("No token refresh data payload returned"))
            
            tokenManager.saveAccessToken(refreshResponse.accessToken)
            Result.success(refreshResponse.accessToken)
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

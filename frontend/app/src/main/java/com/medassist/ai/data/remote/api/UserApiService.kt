package com.medassist.ai.data.remote.api

import com.medassist.ai.data.remote.dto.common.ApiResponseDto
import com.medassist.ai.data.remote.dto.user.UserDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PUT
import kotlinx.serialization.Serializable

@Serializable
data class UserProfileUpdateRequest(
    val full_name: String? = null,
    val phone: String? = null,
    val date_of_birth: String? = null,
    val gender: String? = null,
    val preferred_lang: String? = null
)

@Serializable
data class UserProfileUpdateResponse(
    val uuid: String,
    val updated_at: String
)

@Serializable
data class HealthProfileUpdateRequest(
    val height_cm: Double?,
    val weight_kg: Double?,
    val blood_group: String?,
    val allergies: List<String>,
    val chronic_conditions: List<String>,
    val current_medications: List<String>
)

@Serializable
data class HealthProfileUpdateResponse(
    val message: String
)

interface UserApiService {
    @GET("api/v1/users/me")
    suspend fun getProfile(): Response<ApiResponseDto<UserDto>>

    @PUT("api/v1/users/me")
    suspend fun updateProfile(
        @Body request: UserProfileUpdateRequest
    ): Response<ApiResponseDto<UserProfileUpdateResponse>>

    @PUT("api/v1/users/me/health-profile")
    suspend fun updateHealthProfile(
        @Body request: HealthProfileUpdateRequest
    ): Response<ApiResponseDto<HealthProfileUpdateResponse>>
}

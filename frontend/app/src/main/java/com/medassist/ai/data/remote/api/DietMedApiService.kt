package com.medassist.ai.data.remote.api

import com.medassist.ai.data.remote.dto.common.ApiResponseDto
import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

@Serializable
data class MedicationReminderDto(
    val uuid: String,
    val medication_name: String,
    val dosage: String,
    val frequency: String,
    val reminder_time: String,
    val is_active: Boolean,
    val end_date: String? = null
)

@Serializable
data class MedicationReminderCreateRequest(
    val medication_name: String,
    val dosage: String,
    val frequency: String,
    val reminder_time: String,
    val end_date: String? = null
)

@Serializable
data class DietLogDto(
    val uuid: String,
    val meal_type: String,
    val food_name: String,
    val calories: Int,
    val water_ml: Int,
    val log_date: String
)

@Serializable
data class DietLogCreateRequest(
    val meal_type: String,
    val food_name: String,
    val calories: Int,
    val water_ml: Int
)

@Serializable
data class DietSuggestionDto(
    val recommended_foods: List<String>,
    val avoid_foods: List<String>,
    val advice: String
)

@Serializable
data class HealthMetricDto(
    val uuid: String,
    val metric_name: String,
    val metric_value: Float,
    val log_date: String
)

@Serializable
data class HealthMetricCreateRequest(
    val metric_name: String,
    val metric_value: Float
)

@Serializable
data class NotificationDto(
    val uuid: String,
    val title: String,
    val message: String,
    val is_read: Boolean
)

interface DietMedApiService {
    @GET("api/v1/diet-med/medications")
    suspend fun getMedications(): Response<ApiResponseDto<List<MedicationReminderDto>>>

    @POST("api/v1/diet-med/medications")
    suspend fun createMedication(
        @Body request: MedicationReminderCreateRequest
    ): Response<ApiResponseDto<MedicationReminderDto>>

    @PUT("api/v1/diet-med/medications/{uuid}/toggle")
    suspend fun toggleMedication(
        @Path("uuid") uuid: String
    ): Response<ApiResponseDto<MedicationReminderDto>>

    @GET("api/v1/diet-med/diet/logs")
    suspend fun getDietLogs(): Response<ApiResponseDto<List<DietLogDto>>>

    @POST("api/v1/diet-med/diet/logs")
    suspend fun createDietLog(
        @Body request: DietLogCreateRequest
    ): Response<ApiResponseDto<DietLogDto>>

    @GET("api/v1/diet-med/diet/suggestions")
    suspend fun getDietSuggestions(): Response<ApiResponseDto<DietSuggestionDto>>

    @GET("api/v1/diet-med/analytics/metrics")
    suspend fun getHealthMetrics(): Response<ApiResponseDto<List<HealthMetricDto>>>

    @POST("api/v1/diet-med/analytics/metrics")
    suspend fun logHealthMetric(
        @Body request: HealthMetricCreateRequest
    ): Response<ApiResponseDto<HealthMetricDto>>

    @GET("api/v1/diet-med/notifications")
    suspend fun getNotifications(): Response<ApiResponseDto<List<NotificationDto>>>

    @PUT("api/v1/diet-med/notifications/read")
    suspend fun markNotificationsRead(): Response<ApiResponseDto<Unit>>
}

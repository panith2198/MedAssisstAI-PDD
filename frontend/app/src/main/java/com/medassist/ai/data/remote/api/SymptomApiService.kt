package com.medassist.ai.data.remote.api

import com.medassist.ai.data.remote.dto.common.ApiResponseDto
import com.medassist.ai.data.remote.dto.common.PaginatedResponseDto
import com.medassist.ai.data.remote.dto.symptom.SymptomAnalyzeRequestDto
import com.medassist.ai.data.remote.dto.symptom.SymptomAnalyzeResponseDto
import kotlinx.serialization.json.JsonObject
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface SymptomApiService {
    @POST("api/v1/symptoms/analyze")
    suspend fun analyzeSymptoms(
        @Body request: SymptomAnalyzeRequestDto
    ): Response<ApiResponseDto<SymptomAnalyzeResponseDto>>

    @GET("api/v1/symptoms/history")
    suspend fun getSymptomHistory(
        @Query("page") page: Int,
        @Query("page_size") pageSize: Int
    ): Response<ApiResponseDto<PaginatedResponseDto<SymptomAnalyzeResponseDto>>>

    @GET("api/v1/symptoms/{check_id}")
    suspend fun getSymptomCheckDetails(
        @Path("check_id") checkId: String
    ): Response<ApiResponseDto<SymptomAnalyzeResponseDto>>

    @DELETE("api/v1/symptoms/{check_id}")
    suspend fun deleteSymptomCheck(
        @Path("check_id") checkId: String
    ): Response<ApiResponseDto<JsonObject>>
}

package com.medassist.ai.data.remote.api

import com.medassist.ai.data.remote.dto.auth.*
import com.medassist.ai.data.remote.dto.common.ApiResponseDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface AuthApiService {
    @POST("api/v1/auth/register")
    suspend fun register(
        @Body request: RegisterRequestDto
    ): Response<ApiResponseDto<LoginResponseDto>>

    @POST("api/v1/auth/login")
    suspend fun login(
        @Body request: LoginRequestDto
    ): Response<ApiResponseDto<LoginResponseDto>>

    @POST("api/v1/auth/refresh")
    suspend fun refresh(
        @Body request: TokenRefreshRequestDto
    ): Response<ApiResponseDto<TokenRefreshResponseDto>>

    @POST("api/v1/auth/logout")
    suspend fun logout(): Response<ApiResponseDto<Unit>>

    @POST("api/v1/auth/verify-email")
    suspend fun verifyEmail(
        @Body request: VerifyEmailRequestDto
    ): Response<ApiResponseDto<MessageResponseDto>>

    @POST("api/v1/auth/forgot-password")
    suspend fun forgotPassword(
        @Body request: ForgotPasswordRequestDto
    ): Response<ApiResponseDto<MessageResponseDto>>

    @POST("api/v1/auth/reset-password")
    suspend fun resetPassword(
        @Body request: ResetPasswordDto
    ): Response<ApiResponseDto<MessageResponseDto>>
}

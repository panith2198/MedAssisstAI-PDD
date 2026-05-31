package com.medassist.ai.data.remote.dto.common

import kotlinx.serialization.Serializable

@Serializable
data class ApiResponseDto<T>(
    val success: Boolean,
    val data: T?,
    val message: String,
    val requestId: String,
    val timestamp: String
) {
    companion object {
        fun <T> success(data: T): ApiResponseDto<T> {
            return ApiResponseDto(
                success = true,
                data = data,
                message = "Success",
                requestId = "",
                timestamp = System.currentTimeMillis().toString()
            )
        }
    }
}
